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
 * The import phase of a V8 module request.
 *
 * @since 6.0.6
 */
public enum V8ModuleImportPhase {
    /**
     * Import the module source.
     *
     * @since 6.0.6
     */
    Source(0, "Source"),
    /**
     * Defer module evaluation.
     *
     * @since 6.0.6
     */
    Defer(1, "Defer"),
    /**
     * Evaluate the module as part of a regular import or re-export.
     *
     * @since 6.0.6
     */
    Evaluation(2, "Evaluation");

    private static final int LENGTH = 3;
    private static final V8ModuleImportPhase[] PHASES = new V8ModuleImportPhase[LENGTH];

    static {
        Stream.of(values()).forEach(phase -> PHASES[phase.getId()] = phase);
    }

    private final int id;
    private final String name;

    V8ModuleImportPhase(int id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * Parses the import phase by ID.
     *
     * @param id the ID
     * @return the import phase
     * @since 6.0.6
     */
    public static V8ModuleImportPhase parse(int id) {
        return id >= 0 && id < LENGTH ? PHASES[id] : Evaluation;
    }

    /**
     * Gets the phase ID.
     *
     * @return the ID
     * @since 6.0.6
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the phase name.
     *
     * @return the name
     * @since 6.0.6
     */
    public String getName() {
        return name;
    }
}
