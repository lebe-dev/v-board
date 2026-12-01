package ru.tinyops.android.vboard;

import java.nio.ByteBuffer;
import org.pytorch.executorch.DType;
import org.pytorch.executorch.Tensor;

/** Boolean tensor bridge for ExecuTorch 1.5, whose Kotlin factory has no BooleanArray overload. */
final class BoolTensor extends Tensor {
    private final ByteBuffer data;

    BoolTensor(boolean[] values) {
        super(new long[] {1, values.length});
        data = Tensor.allocateByteBuffer(values.length);
        for (boolean value : values) data.put(value ? (byte) 1 : (byte) 0);
        data.rewind();
    }

    @Override public DType dtype() { return DType.BOOL; }
    @Override public ByteBuffer getRawDataBuffer() { data.rewind(); return data; }
}
