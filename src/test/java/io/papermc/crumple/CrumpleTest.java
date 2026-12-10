/*
 * Copyright (C) 2026 PaperMC Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.papermc.crumple;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.crumple.CrumpleImplementation.Variant;
import io.papermc.crumple.CrumpleLoadFailure.Feature;
import io.papermc.crumple.compression.JavaCrumpleCompressor;
import io.papermc.crumple.encryption.JavaCrumpleCipher;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CrumpleTest {

  private static final CrumpleOptions JAVA_ONLY =
      CrumpleOptions.defaults().withNativesEnabled(false);

  @Test
  void disabledNativesUseJava() {
    CrumpleLoadResult result = Crumple.loadAll(JAVA_ONLY);

    assertEquals("Java", result.compress().name());
    assertFalse(result.compress().isNative());
    assertSame(JavaCrumpleCompressor.FACTORY, result.compress().factory());

    assertEquals("Java", result.cipher().name());
    assertFalse(result.cipher().isNative());
    assertSame(JavaCrumpleCipher.FACTORY, result.cipher().factory());

    assertTrue(result.failures().isEmpty(), () -> "unexpected " + result.failures());
  }

  @Test
  void useBeforeLoadThrows() {
    Crumple.State state = new Crumple.State();
    assertThrows(IllegalStateException.class, state::result);
  }

  @Test
  void secondLoadThrows() {
    Crumple.State state = new Crumple.State();
    CrumpleLoadResult first = state.load(JAVA_ONLY);
    assertSame(first, state.result());
    assertThrows(IllegalStateException.class, () -> state.load(JAVA_ONLY));
  }

  @Test
  void globalLoadReturnsTheLoadedImplementations() {
    CrumpleLoadResult result = CrumpleTestSupport.load();
    assertSame(result.compress(), Crumple.compress());
    assertSame(result.cipher(), Crumple.cipher());
    assertThrows(IllegalStateException.class, () -> Crumple.load(CrumpleOptions.defaults()));
  }

  @Test
  void failedVariantsAreReported() {
    NativeSetupException boom = new NativeSetupException("boom");
    List<CrumpleLoadFailure> failures = new ArrayList<>();
    CrumpleImplementation<String> impl = CrumpleImplementation.select(Feature.COMPRESSION,
        List.of(
            Variant.ofNative(() -> true, () -> {
              throw boom;
            }, "broken", "native"),
            Variant.ofNative(() -> false, () -> {
            }, "other platform", "unused"),
            Variant.ofJava("java")
        ), failures);

    assertEquals("Java", impl.name());
    assertFalse(impl.isNative());
    assertEquals("java", impl.factory());
    assertEquals(1, failures.size(), () -> "unexpected " + failures);
    assertEquals(Feature.COMPRESSION, failures.get(0).feature());
    assertEquals("broken", failures.get(0).variant());
    assertSame(boom, failures.get(0).cause());
  }

  @Test
  void loadedNativeIsReportedAsNative() {
    List<CrumpleLoadFailure> failures = new ArrayList<>();
    CrumpleImplementation<String> impl = CrumpleImplementation.select(Feature.ENCRYPTION,
        List.of(
            Variant.ofNative(() -> true, () -> {
            }, "working", "native"),
            Variant.ofJava("java")
        ), failures);

    assertEquals("working", impl.name());
    assertTrue(impl.isNative());
    assertEquals("native", impl.factory());
    assertTrue(failures.isEmpty());
  }
}
