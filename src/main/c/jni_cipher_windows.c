#include <windows.h>
#include <bcrypt.h>
#include <jni.h>
#include <stdlib.h>
#include "jni_util.h"

typedef unsigned char byte;

// CNG updates the IV buffer on every call, so it carries the CFB8 state from one process() call
// to the next.
typedef struct {
    BCRYPT_ALG_HANDLE alg;
    BCRYPT_KEY_HANDLE key;
    BOOL encrypt;
    UCHAR iv[16];
} crumple_cipher;

JNIEXPORT jlong JNICALL
Java_io_papermc_crumple_internal_encryption_OpenSslCipherImpl_init(JNIEnv *env,
    jclass clazz,
    jbyteArray key,
    jbyteArray iv,
    jboolean encrypt)
{
    if (key == NULL) {
        throwException(env, "java/lang/NullPointerException", "key");
        return 0;
    }
    if (iv == NULL) {
        throwException(env, "java/lang/NullPointerException", "iv");
        return 0;
    }

    jsize keyLen = (*env)->GetArrayLength(env, key);
    if (keyLen != 16) {
        throwException(env, "java/lang/IllegalArgumentException", "key not 16 bytes");
        return 0;
    }

    jsize ivLen = (*env)->GetArrayLength(env, iv);
    if (ivLen != 16) {
        throwException(env, "java/lang/IllegalArgumentException", "IV not 16 bytes");
        return 0;
    }

    // Since we know the array size is always bounded, we can just use Get<Primitive>ArrayRegion
    // and save ourselves some error-checking headaches. The key buffer holds key material, so it
    // is wiped before returning on every path, as is the context on failure.
    jbyte keyBytes[16];
    jlong ret = 0;
    DWORD blockLength = 1; // CFB8: feed back one byte at a time
    crumple_cipher *cipher = calloc(1, sizeof(crumple_cipher));
    if (cipher == NULL) {
        throwException(env, "java/lang/OutOfMemoryError", "allocate cipher");
        return 0;
    }
    cipher->encrypt = encrypt ? TRUE : FALSE;

    (*env)->GetByteArrayRegion(env, key, 0, keyLen, keyBytes);
    if ((*env)->ExceptionCheck(env)) {
        goto cleanup;
    }

    (*env)->GetByteArrayRegion(env, iv, 0, ivLen, (jbyte *) cipher->iv);
    if ((*env)->ExceptionCheck(env)) {
        goto cleanup;
    }

    // Before 26.4, the protocol used the shared secret as both the key and the IV. That is the
    // caller's business now: the Java side passes the key as the IV for those older protocols.
    if (!BCRYPT_SUCCESS(BCryptOpenAlgorithmProvider(&cipher->alg, BCRYPT_AES_ALGORITHM, NULL, 0))) {
        throwException(env, "java/security/GeneralSecurityException", "CNG open AES provider");
        goto cleanup;
    }

    if (!BCRYPT_SUCCESS(BCryptSetProperty(cipher->alg,
            BCRYPT_CHAINING_MODE,
            (PUCHAR) BCRYPT_CHAIN_MODE_CFB,
            sizeof(BCRYPT_CHAIN_MODE_CFB),
            0))) {
        throwException(env, "java/security/GeneralSecurityException", "CNG set CFB chaining mode");
        goto cleanup;
    }

    if (!BCRYPT_SUCCESS(BCryptGenerateSymmetricKey(cipher->alg,
            &cipher->key,
            NULL,
            0,
            (PUCHAR) keyBytes,
            16,
            0))) {
        throwException(env, "java/security/GeneralSecurityException", "CNG generate key");
        goto cleanup;
    }

    if (!BCRYPT_SUCCESS(BCryptSetProperty(cipher->key,
            BCRYPT_MESSAGE_BLOCK_LENGTH,
            (PUCHAR) &blockLength,
            sizeof(blockLength),
            0))) {
        throwException(env, "java/security/GeneralSecurityException", "CNG set CFB8 block length");
        goto cleanup;
    }

    ret = (jlong) cipher;

cleanup:
    SecureZeroMemory(keyBytes, sizeof(keyBytes));
    if (ret == 0) {
        if (cipher->key != NULL) {
            BCryptDestroyKey(cipher->key);
        }
        if (cipher->alg != NULL) {
            BCryptCloseAlgorithmProvider(cipher->alg, 0);
        }
        SecureZeroMemory(cipher, sizeof(crumple_cipher));
        free(cipher);
    }
    return ret;
}

JNIEXPORT void JNICALL
Java_io_papermc_crumple_internal_encryption_OpenSslCipherImpl_free(JNIEnv *env,
    jclass clazz,
    jlong ptr)
{
    crumple_cipher *cipher = (crumple_cipher *) ptr;
    BCryptDestroyKey(cipher->key);
    BCryptCloseAlgorithmProvider(cipher->alg, 0);
    SecureZeroMemory(cipher, sizeof(crumple_cipher));
    free(cipher);
}

JNIEXPORT void JNICALL
Java_io_papermc_crumple_internal_encryption_OpenSslCipherImpl_process(JNIEnv *env,
    jclass clazz,
    jlong ptr,
    jlong source,
    jint len,
    jlong dest)
{
    crumple_cipher *cipher = (crumple_cipher *) ptr;
    ULONG written;
    NTSTATUS status;
    if (cipher->encrypt) {
        status = BCryptEncrypt(cipher->key, (PUCHAR) source, (ULONG) len, NULL, cipher->iv, sizeof(cipher->iv),
            (PUCHAR) dest, (ULONG) len, &written, 0);
    } else {
        status = BCryptDecrypt(cipher->key, (PUCHAR) source, (ULONG) len, NULL, cipher->iv, sizeof(cipher->iv),
            (PUCHAR) dest, (ULONG) len, &written, 0);
    }
    if (!BCRYPT_SUCCESS(status)) {
        throwException(env, "java/lang/IllegalStateException", "CNG process");
    }
}
