/*
 * Copyright (c) 2021-2027. caoccao.com Sam Cao
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.caoccao.javet.enums;

import com.caoccao.javet.interfaces.IEnumBitset;

/**
 * The property attributes reported by V8.
 *
 * @since 6.0.6
 */
public enum V8PropertyAttribute implements IEnumBitset {
    /**
     * The property exists and has no attribute flags.
     *
     * @since 6.0.6
     */
    None(0),
    /**
     * The data property is not writable.
     *
     * @since 6.0.6
     */
    ReadOnly(1 << 0),
    /**
     * The property is not enumerable.
     *
     * @since 6.0.6
     */
    DontEnum(1 << 1),
    /**
     * The property is not configurable.
     *
     * @since 6.0.6
     */
    DontDelete(1 << 2);

    private final int value;

    V8PropertyAttribute(int value) {
        this.value = value;
    }

    @Override
    public int getValue() {
        return value;
    }
}
