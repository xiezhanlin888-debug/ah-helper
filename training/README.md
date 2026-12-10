# 牌面分类模型训练

目标：输入 64x64 牌面裁剪，输出 13 类点数（A,2..10,J,Q,K）。

## 数据

- 每类 200~500 张，从游戏截图裁出
- 目录结构：

```
dataset/
  A/ 2/ 3/ ... 10/ J/ Q/ K/
```

## 训练（TensorFlow 2.x）

```python
import tensorflow as tf
ds = tf.keras.utils.image_dataset_from_directory("dataset", image_size=(64,64), batch_size=32)
model = tf.keras.Sequential([
    tf.keras.layers.Rescaling(1/255., input_shape=(64,64,3)),
    tf.keras.layers.Conv2D(32,3,activation="relu"),
    tf.keras.layers.MaxPooling2D(),
    tf.keras.layers.Conv2D(64,3,activation="relu"),
    tf.keras.layers.MaxPooling2D(),
    tf.keras.layers.Flatten(),
    tf.keras.layers.Dense(128,activation="relu"),
    tf.keras.layers.Dense(13,activation="softmax"),
])
model.compile(optimizer="adam", loss="sparse_categorical_crossentropy", metrics=["accuracy"])
model.fit(ds, epochs=12)
model.save("cards.keras")
```

## 导出 TFLite

```python
import tensorflow as tf
c = tf.lite.TFLiteConverter.from_keras_model(tf.keras.models.load_model("cards.keras"))
open("cards.tflite","wb").write(c.convert())
```

上传到任意直链，App 设置页填 URL 与 SHA-256 即自动下载。
