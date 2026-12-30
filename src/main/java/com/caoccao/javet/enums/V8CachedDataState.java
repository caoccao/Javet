/*
 * Copyright (c) 2027. caoccao.com Sam Cao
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

import java.util.stream.Stream;

/**
 * The state of the cached data supplied when compiling a script, module, or function.
 *
 * @since 6.0.6
 */
public enum V8CachedDataState {
    /**
     * No cached data was supplied. This is the default state.
     *
     * @since 6.0.6
     */
    None(0, "None"),
    /**
     * Cached data was supplied and V8 reported no rejection.
     * V8 may have used its in-memory cache without reading the supplied data.
     *
     * @since 6.0.6
     */
    Accepted(1, "Accepted"),
    /**
     * V8 rejected the supplied cached data and compiled the source instead.
     *
     * @since 6.0.6
     */
    Rejected(2, "Rejected");

    private static final int LENGTH = 3;
    private static final V8CachedDataState[] STATES = new V8CachedDataState[LENGTH];

    static {
        Stream.of(values()).forEach(state -> STATES[state.getId()] = state);
    }

    private final int id;
    private final String name;

    V8CachedDataState(int id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Parses the cached data state by ID.
     *
     * @param id the ID
     * @return the cached data state
     * @since 6.0.6
     */
    public static V8CachedDataState parse(int id) {
        return id >= 0 && id < LENGTH ? STATES[id] : None;
    }

    /**
     * Gets the state ID.
     *
     * @return the ID
     * @since 6.0.6
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the state name.
     *
     * @return the name
     * @since 6.0.6
     */
    public String getName() {
        return name;
    }
}
