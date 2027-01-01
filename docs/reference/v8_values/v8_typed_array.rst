==============
V8 Typed Array
==============

There are 12 typed array supported. They are as follows.

=================== =========================== =============== =========== =======================
Type                Value Range                 Size in bytes   Java Type   Web IDL type
=================== =========================== =============== =========== =======================
Int8Array           -128 to 127                 1               byte        byte
Uint8Array          0 to 255                    1               byte        octet
Uint8ClampedArray   0 to 255                    1               byte        octet
Int16Array          -32768 to 32767             2               short       short
Uint16Array         0 to 65535                  2               short       unsigned short
Int32Array          -2147483648 to 2147483647   4               int         long
Uint32Array         0 to 4294967295             4               int         unsigned long
Float16Array        -65504 to 65504             2               short       N/A
Float32Array        -3.4e38 to 3.4e38           4               int         unrestricted float
Float64Array        -1.8e308 to 1.8e308         8               double      unrestricted double
BigInt64Array       -2^63 to 2^63 - 1           8               long        bigint
BigUint64Array      0 to 2^64 - 1               8               long        bigint
=================== =========================== =============== =========== =======================

Play with V8ValueTypedArray
===========================

All typed array share the same V8 value type ``V8ValueTypedArray``. They can be differentiated by their ``getType()`` which is an enum indicating their actual types. There is a buffer associated with the ``V8ValueTypedArray``. That buffer is the actual shared memory between JVM and V8. In other words, there is zero memory copy between JVM and V8 if ``V8ValueTypedArray`` is used. Many performance sensitive applications usually exchange data via ``V8ValueTypedArray``. There are a set of ``from****`` and ``to****`` API for the data exchange.

.. code-block:: java

    try (V8ValueTypedArray v8ValueTypedArray = v8Runtime.createV8ValueTypedArray(
        V8ValueType.Int8Array, 4)) {
        assertEquals(4, v8ValueTypedArray.getLength());
        assertEquals(1, v8ValueTypedArray.getSizeInBytes());
        assertEquals(4, v8ValueTypedArray.getByteLength());
        assertEquals(0, v8ValueTypedArray.getByteOffset());
        assertEquals(V8ValueType.Int8Array, v8ValueTypedArray.getType());
        try (V8ValueArrayBuffer v8ValueArrayBuffer = v8ValueTypedArray.getBuffer()) {
            v8ValueArrayBuffer.fromBytes(new byte[]{ (byte) 1, (byte) 2, (byte) 3, (byte) 4,});
        }
    }

Create Views over an Existing Buffer
====================================

``V8Runtime`` and ``V8Scope`` can create typed arrays over an existing ``ArrayBuffer`` or ``SharedArrayBuffer`` from the same runtime. All views share the original bytes. The buffer's current byte length must fit in a Java ``int``. The offset is measured in bytes and must be a multiple of the element size. The length counts elements.

.. code-block:: java

    try (V8ValueArrayBuffer buffer = v8Runtime.createV8ValueArrayBuffer(16);
         V8ValueTypedArray whole = v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer);
         V8ValueTypedArray tail = v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4);
         V8ValueTypedArray pair = v8Runtime.createV8ValueTypedArray(V8ValueType.Int32Array, buffer, 4, 2)) {
        assertEquals(4, whole.getLength());
        assertEquals(3, tail.getLength());
        assertEquals(2, pair.getLength());
        pair.set(0, 42);
        assertEquals(42, whole.getInteger(1));
        assertEquals(42, tail.getInteger(0));
    }

Omit the length or pass any negative length to cover the rest of an existing buffer. On a fixed buffer, the remaining bytes must form complete elements. On a resizable or growable buffer, the view tracks the number of complete elements as the buffer changes. A non-negative length, including zero, creates a fixed-length view. Allocating a new buffer requires a non-negative length.

Use ``copyContents()`` to copy only the bytes in the view. The ``from*()`` and ``to*()`` methods operate on the entire backing buffer.

Play with Float16Array
======================

``Float16Array`` was `introduced to V8 in Mar, 2024 <https://blog.seokho.dev/development/2024/03/03/V8-Float16Array.html>`_ as an implementation of TC39 `proposal-float16array <https://github.com/tc39/proposal-float16array>`_. It's quite special because there is no float 16 in Java, so has to be mapped to ``short``.

Javet borrows ``Float16`` from the `Android FP16 implementation <https://android.googlesource.com/platform/libcore/+/master/luni/src/main/java/libcore/util/FP16.java>`_ (copyright preserved) to allow easy translation between ``short`` and ``float``. Just call ``short toHalf(float f)`` or ``float toFloat(short h)`` to complete the translation.

``Float16Array`` has been enabled by default since V8 v13.8 (Chrome M138), so it no longer has to be turned on explicitly.

In V8 mode, V8 has removed the ``--js-float16array`` flag altogether and rejects it with ``unrecognized flag --js-float16array``, so ``V8Flags.setJsFloat16Array()`` has been removed as well.

In Node.js mode, ``NodeFlags.setJsFloat16Array()`` is kept for backward compatibility. Node.js still accepts the flag, but it no longer has any effect.

.. code-block:: java

    // Node.js mode
    NodeRuntimeOptions.NODE_FLAGS.setJsFloat16Array(true);

Please review the :extsource3:`test cases <../../../src/test/java/com/caoccao/javet/values/reference/TestV8ValueTypedArray.java>` for more detail.
