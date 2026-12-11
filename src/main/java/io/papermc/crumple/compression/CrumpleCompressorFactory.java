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

package io.papermc.crumple.compression;

import io.papermc.crumple.BufferPreferring;

/**
 * Creates {@link CrumpleCompressor}s. Obtain one with
 * {@code Crumple.compress().factory()}. Its {@link #preferredBufferType()} is that of every
 * compressor it creates. Thread-safe.
 */
public interface CrumpleCompressorFactory extends BufferPreferring {

  /**
   * Creates a compressor.
   *
   * @param level the compression level: {@code -1} for the default, or {@code 1} (fastest) to
   *     {@code 9} (smallest)
   * @return a new compressor, to be closed by the caller
   * @throws IllegalArgumentException if the level is not supported by this implementation
   */
  CrumpleCompressor create(int level);
}
