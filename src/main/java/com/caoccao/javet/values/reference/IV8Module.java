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

package com.caoccao.javet.values.reference;

import com.caoccao.javet.annotations.CheckReturnValue;
import com.caoccao.javet.enums.V8ModuleImportPhase;
import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.IV8Executable;
import com.caoccao.javet.values.IV8ValueNonProxyable;
import com.caoccao.javet.values.V8Value;

/**
 * The interface IV8Module.
 *
 * @since 0.8.0
 */
@SuppressWarnings("unchecked")
public interface IV8Module
        extends IV8Cacheable, IV8ValueReference, IV8Executable, IV8ValueNonProxyable {
    /**
     * The constant Uninstantiated.
     *
     * @since 0.8.0
     */
    int Uninstantiated = 0;
    /**
     * The constant Instantiating.
     *
     * @since 0.8.0
     */
    int Instantiating = 1;
    /**
     * The constant Instantiated.
     *
     * @since 0.8.0
     */
    int Instantiated = 2;
    /**
     * The constant Evaluating.
     *
     * @since 0.8.0
     */
    int Evaluating = 3;
    /**
     * The constant Evaluated.
     *
     * @since 0.8.0
     */
    int Evaluated = 4;
    /**
     * The constant Errored.
     *
     * @since 0.8.0
     */
    int Errored = 5;

    /**
     * Evaluate the module.
     *
     * @param <T> the type parameter
     * @return the t
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    default <T extends V8Value> T evaluate() throws JavetException {
        return evaluate(true);
    }

    /**
     * Evaluate the module.
     *
     * @param <T>            the type parameter
     * @param resultRequired the result required
     * @return the t
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    <T extends V8Value> T evaluate(boolean resultRequired) throws JavetException;

    @Override
    @CheckReturnValue
    default <T extends V8Value> T execute(boolean resultRequired) throws JavetException {
        if (getStatus() == Uninstantiated) {
            if (!instantiate()) {
                return (T) getV8Runtime().createV8ValueUndefined();
            }
        }
        if (getStatus() == Instantiated) {
            return evaluate(resultRequired);
        }
        return (T) getV8Runtime().createV8ValueUndefined();
    }

    /**
     * Gets exception.
     *
     * @return the exception
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    V8ValueError getException() throws JavetException;

    /**
     * Returns the identity hash for this object. The current implementation
     * uses an inline property on the object to store the identity hash.
     * <p>
     * The return value will never be 0. Also, it is not guaranteed to be
     * unique.
     *
     * @return the identity hash
     * @throws JavetException the javet exception
     * @since 3.1.0
     */
    int getIdentityHash() throws JavetException;

    /**
     * Gets the direct static imports and re-exports in V8 request order.
     * This is available immediately after compilation without resolving or evaluating modules.
     * V8 combines equivalent requests and excludes dynamic imports.
     *
     * @return the request snapshots, or an empty array for modules with no requests
     * @throws JavetException the javet exception
     * @since 6.0.6
     */
    ModuleRequest[] getModuleRequests() throws JavetException;

    /**
     * Gets namespace.
     * <p>
     * The module's status must be at least kInstantiated.
     * Otherwise, undefined is returned.
     *
     * @return the namespace
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    @CheckReturnValue
    V8Value getNamespace() throws JavetException;

    /**
     * Gets resource name.
     *
     * @return the resource name
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    String getResourceName() throws JavetException;

    /**
     * Gets script id.
     * <p>
     * The module must be a SourceTextModule and must not have a kErrored status.
     * Otherwise, -1 is returned.
     *
     * @return the script id
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    int getScriptId() throws JavetException;

    /**
     * Gets status.
     *
     * @return the status
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    int getStatus() throws JavetException;

    /**
     * Instantiate.
     *
     * @return true : instantiated, false : not instantiated
     * @throws JavetException the javet exception
     * @since 0.8.0
     */
    boolean instantiate() throws JavetException;

    /**
     * Checks whether this module or any of its dependencies contains top-level await.
     *
     * @return true if the instantiated graph is asynchronous, false before instantiation or for a synchronous graph
     * @throws JavetException the javet exception
     * @since 6.0.6
     */
    boolean isGraphAsync() throws JavetException;

    /**
     * Is source text module.
     *
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 3.0.1
     */
    boolean isSourceTextModule() throws JavetException;

    /**
     * Is synthetic module.
     *
     * @return true : yes, false : no
     * @throws JavetException the javet exception
     * @since 3.0.1
     */
    boolean isSyntheticModule() throws JavetException;

    @Override
    default <T, V extends V8Value> T toObject(V v8Value) throws JavetException {
        return getV8Runtime().toObject(v8Value);
    }

    @Override
    @CheckReturnValue
    default <T, V extends V8Value> V toV8Value(T object) throws JavetException {
        return getV8Runtime().toV8Value(object);
    }

    /**
     * An import attribute and its position in the module source.
     *
     * @since 6.0.6
     */
    final class ImportAttribute {
        private final String key;
        private final int sourceOffset;
        private final String value;

        private ImportAttribute(String key, String value, int sourceOffset) {
            this.key = key;
            this.value = value;
            this.sourceOffset = sourceOffset;
        }

        /**
         * Gets the attribute key.
         *
         * @return the key
         * @since 6.0.6
         */
        public String getKey() {
            return key;
        }

        /**
         * Gets the start of the attribute key in the module source.
         *
         * @return the zero-based UTF-16 offset
         * @since 6.0.6
         */
        public int getSourceOffset() {
            return sourceOffset;
        }

        /**
         * Gets the attribute value.
         *
         * @return the value
         * @since 6.0.6
         */
        public String getValue() {
            return value;
        }
    }

    /**
     * An immutable snapshot of a static module request.
     *
     * @since 6.0.6
     */
    final class ModuleRequest {
        private final ImportAttribute[] importAttributes;
        private final V8ModuleImportPhase phase;
        private final int sourceOffset;
        private final String specifier;

        private ModuleRequest(String specifier, int sourceOffset, int phase, ImportAttribute[] importAttributes) {
            this.specifier = specifier;
            this.sourceOffset = sourceOffset;
            this.phase = V8ModuleImportPhase.parse(phase);
            this.importAttributes = importAttributes;
        }

        /**
         * Gets the import attributes in V8 order.
         *
         * @return the import attributes, or an empty array if none were specified
         * @since 6.0.6
         */
        public ImportAttribute[] getImportAttributes() {
            return importAttributes.clone();
        }

        /**
         * Gets the import phase.
         *
         * @return the phase
         * @since 6.0.6
         */
        public V8ModuleImportPhase getPhase() {
            return phase;
        }

        /**
         * Gets the position of the opening quote of the module specifier.
         *
         * @return the zero-based UTF-16 offset in the module source
         * @since 6.0.6
         */
        public int getSourceOffset() {
            return sourceOffset;
        }

        /**
         * Gets the module specifier before resolution.
         *
         * @return the specifier
         * @since 6.0.6
         */
        public String getSpecifier() {
            return specifier;
        }
    }
}
