"""Real-ESRGAN (realesr-general-x4v3, SRVGGNetCompact) without PyTorch: weights -> ONNX -> onnxruntime."""
import os, pickle, zipfile
import numpy as np
import onnx
from onnx import helper, TensorProto, numpy_helper
import onnxruntime as ort

class _Storage:
    def __init__(self, dtype): self.dtype = dtype

def load_pth(path):
    z = zipfile.ZipFile(path)
    root = z.namelist()[0].split('/')[0]
    dt = {'FloatStorage': np.float32, 'HalfStorage': np.float16}

    class U(pickle.Unpickler):
        def find_class(self, mod, name):
            if mod == 'torch._utils' and name == '_rebuild_tensor_v2':
                def rebuild(storage, offset, size, stride, *a):
                    key, dtype = storage
                    buf = np.frombuffer(z.read(f'{root}/data/{key}'), dtype=dtype)
                    n = int(np.prod(size)) if size else 1
                    arr = buf[offset:offset + n]
                    return np.lib.stride_tricks.as_strided(arr, shape=size, strides=[s * arr.itemsize for s in stride]).copy() if size else arr.copy()
                return rebuild
            if mod == 'torch' and name.endswith('Storage'):
                return name
            if mod == 'collections' and name == 'OrderedDict':
                import collections; return collections.OrderedDict
            return super().find_class(mod, name)

        def persistent_load(self, pid):
            # ('storage', storage_type, key, location, numel)
            return (pid[2], dt.get(pid[1] if isinstance(pid[1], str) else pid[1].__name__, np.float32))

    d = U(z.open(f'{root}/data.pkl')).load()
    if 'params_ema' in d: d = d['params_ema']
    elif 'params' in d: d = d['params']
    return {k: np.asarray(v, dtype=np.float32) for k, v in d.items()}

def build_onnx(w, scale=4):
    idx = sorted({int(k.split('.')[1]) for k in w})
    nodes, inits = [], []
    cur = 'x'
    for i in idx:
        p = f'body.{i}'
        if f'{p}.bias' in w or w[f'{p}.weight'].ndim == 4:   # conv
            inits += [numpy_helper.from_array(w[f'{p}.weight'], f'{p}.w'), numpy_helper.from_array(w[f'{p}.bias'], f'{p}.b')]
            nodes.append(helper.make_node('Conv', [cur, f'{p}.w', f'{p}.b'], [f'{p}.o'], pads=[1, 1, 1, 1], kernel_shape=[3, 3]))
        else:                                                 # PReLU
            inits.append(numpy_helper.from_array(w[f'{p}.weight'].reshape(-1, 1, 1), f'{p}.s'))
            nodes.append(helper.make_node('PRelu', [cur, f'{p}.s'], [f'{p}.o']))
        cur = f'{p}.o'
    nodes.append(helper.make_node('DepthToSpace', [cur], ['ps'], blocksize=scale, mode='CRD'))
    inits.append(numpy_helper.from_array(np.array([1, 1, scale, scale], np.float32), 'sc'))
    nodes.append(helper.make_node('Resize', ['x', '', 'sc'], ['base'], mode='nearest'))
    nodes.append(helper.make_node('Add', ['ps', 'base'], ['y']))
    g = helper.make_graph(nodes, 'srvgg',
                          [helper.make_tensor_value_info('x', TensorProto.FLOAT, [1, 3, None, None])],
                          [helper.make_tensor_value_info('y', TensorProto.FLOAT, [1, 3, None, None])], inits)
    m = helper.make_model(g, opset_imports=[helper.make_opsetid('', 17)])
    m.ir_version = 8
    return m

class ESRGAN:
    def __init__(self, pth, threads=None):
        model = build_onnx(load_pth(pth))
        so = ort.SessionOptions()
        if threads: so.intra_op_num_threads = threads
        self.sess = ort.InferenceSession(model.SerializeToString(), so, providers=['CPUExecutionProvider'])

    def upscale(self, bgr):
        """bgr uint8 HxWx3 -> bgr uint8 4Hx4Wx3"""
        x = bgr[:, :, ::-1].astype(np.float32).transpose(2, 0, 1)[None] / 255.0
        y = self.sess.run(None, {'x': x})[0][0]
        return (np.clip(y, 0, 1).transpose(1, 2, 0)[:, :, ::-1] * 255.0 + 0.5).astype(np.uint8)
