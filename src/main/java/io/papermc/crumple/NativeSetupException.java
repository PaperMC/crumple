/*
 * Copyright (C) 2018-2023 Velocity Contributors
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

/**
 * Thrown when a native library variant cannot be extracted or loaded. crumple catches it and falls
 * back to the next variant; it shows up as a {@link CrumpleLoadFailure}.
 */
public class NativeSetupException extends RuntimeException {

  /**
   * Creates an exception without a message.
   */
  public NativeSetupException() {
  }

  /**
   * Creates an exception with a message.
   *
   * @param message the message
   */
  public NativeSetupException(String message) {
    super(message);
  }

  /**
   * Creates an exception with a message and cause.
   *
   * @param message the message
   * @param cause the cause
   */
  public NativeSetupException(String message, Throwable cause) {
    super(message, cause);
  }

  /**
   * Creates an exception with a cause.
   *
   * @param cause the cause
   */
  public NativeSetupException(Throwable cause) {
    super(cause);
  }

  /**
   * Creates an exception, see {@link RuntimeException#RuntimeException(String, Throwable, boolean,
   * boolean)}.
   *
   * @param message the message
   * @param cause the cause
   * @param enableSuppression whether suppression is enabled
   * @param writableStackTrace whether the stack trace is writable
   */
  public NativeSetupException(String message, Throwable cause, boolean enableSuppression,
      boolean writableStackTrace) {
    super(message, cause, enableSuppression, writableStackTrace);
  }
}
