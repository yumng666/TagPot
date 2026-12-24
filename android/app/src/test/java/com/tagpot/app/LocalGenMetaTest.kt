package com.tagpot.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

class LocalGenMetaTest {

    private fun png(vararg chunks: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        bos.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        chunks.forEach { bos.write(it) }
        return bos.toByteArray()
    }

    private fun chunk(type: String, data: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        val n = data.size
        bos.write(byteArrayOf((n ushr 24).toByte(), (n ushr 16).toByte(), (n ushr 8).toByte(), n.toByte()))
        bos.write(type.toByteArray(Charsets.ISO_8859_1))
        bos.write(data)
        bos.write(byteArrayOf(0, 0, 0, 0))       // 测试不校验 CRC
        return bos.toByteArray()
    }

    private fun tEXt(key: String, value: String): ByteArray {
        val bos = ByteArrayOutputStream()
        bos.write(key.toByteArray(Charsets.ISO_8859_1))
        bos.write(0)
        bos.write(value.toByteArray(Charsets.UTF_8))
        return chunk("tEXt", bos.toByteArray())
    }

    private fun zTXt(key: String, value: String): ByteArray {
        val def = Deflater()
        def.setInput(value.toByteArray(Charsets.UTF_8))
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!def.finished()) {
            val n = def.deflate(buf)
            out.write(buf, 0, n)
        }
        def.end()
        val bos = ByteArrayOutputStream()
        bos.write(key.toByteArray(Charsets.ISO_8859_1))
        bos.write(0)
        bos.write(0)                             // zlib 压缩
        bos.write(out.toByteArray())
        return chunk("zTXt", bos.toByteArray())
    }

    private fun iTXt(key: String, value: String): ByteArray {
        val bos = ByteArrayOutputStream()
        bos.write(key.toByteArray(Charsets.ISO_8859_1))
        bos.write(0)
        bos.write(0)                             // 未压缩
        bos.write(0)                             // 压缩方法
        bos.write("en".toByteArray(Charsets.ISO_8859_1))
        bos.write(0)
        bos.write(0)                             // 翻译关键字为空
        bos.write(value.toByteArray(Charsets.UTF_8))
        return chunk("iTXt", bos.toByteArray())
    }

    @Test
    fun pngTextChunksAreRead() {
        val bytes = png(tEXt("parameters", "hello world"), zTXt("Comment", "压缩文本"), iTXt("prompt", "{\"x\":1}"))
        val map = LocalGenMeta.readPngText(bytes.inputStream())
        assertEquals("hello world", map["parameters"])
        assertEquals("压缩文本", map["Comment"])
        assertEquals("{\"x\":1}", map["prompt"])
    }

    @Test
    fun a1111Parameters() {
        val raw = "masterpiece, 1girl, ink wash <lora:add_detail:0.8>\n" +
            "Negative prompt: lowres, bad hands\n" +
            "Steps: 20, Sampler: Euler a, CFG scale: 7, Seed: 123, Model: animagineXL_v3 [abc123], Version: v1.7"
        val bytes = png(tEXt("parameters", raw))
        val text = LocalGenMeta.readPngText(bytes.inputStream())
        val det = LocalGenMeta.detectFromMap(text)
        assertNotNull(det)
        assertEquals("a1111", det!!.engine)
        assertEquals("masterpiece, 1girl, ink wash <lora:add_detail:0.8>", det.prompt)
        assertEquals("animagineXL_v3", det.model)
        assertEquals("lowres, bad hands", det.negative)
        assertEquals(1, det.loras.size)
        assertEquals("add_detail", det.loras[0].first)
        assertEquals(0.8, det.loras[0].second, 0.0001)
    }

    @Test
    fun comfyPromptGraph() {
        val nodes = JSONObject()
        nodes.put("1", JSONObject().put("class_type", "CheckpointLoaderSimple")
            .put("inputs", JSONObject().put("ckpt_name", "models\\sdxl_base.safetensors")))
        nodes.put("2", JSONObject().put("class_type", "CLIPTextEncode")
            .put("inputs", JSONObject().put("text", "a cute cat, ink wash")))
        nodes.put("3", JSONObject().put("class_type", "KSampler")
            .put("inputs", JSONObject().put("positive", org.json.JSONArray(listOf("2", 0)))
                .put("negative", org.json.JSONArray(listOf("4", 0)))))
        nodes.put("4", JSONObject().put("class_type", "CLIPTextEncode")
            .put("inputs", JSONObject().put("text", "blurry")))
        nodes.put("5", JSONObject().put("class_type", "LoraLoader")
            .put("inputs", JSONObject().put("lora_name", "detail.safetensors").put("strength_model", 0.6)))
        val det = LocalGenMeta.detectFromMap(mapOf("prompt" to nodes.toString()))
        assertNotNull(det)
        assertEquals("comfyui", det!!.engine)
        assertEquals("a cute cat, ink wash", det.prompt)
        assertEquals("sdxl_base", det.model)
        assertEquals("blurry", det.negative)
        assertEquals(1, det.loras.size)
        assertEquals("detail", det.loras[0].first)
        assertEquals(0.6, det.loras[0].second, 0.0001)
    }

    @Test
    fun novelAiComment() {
        val comment = JSONObject().put("prompt", "1girl, blue sky").put("uc", "bad").put("steps", 28)
        val map = mapOf("Software" to "NovelAI", "Comment" to comment.toString())
        val det = LocalGenMeta.detectFromMap(map)
        assertNotNull(det)
        assertEquals("novelai", det!!.engine)
        assertEquals("1girl, blue sky", det.prompt)
    }

    @Test
    fun comfyWorkflowFallback() {
        val wf = JSONObject()
        wf.put("nodes", org.json.JSONArray(listOf(
            JSONObject().put("id", 1).put("type", "CheckpointLoaderSimple")
                .put("widgets_values", org.json.JSONArray(listOf("anime_v2.safetensors"))),
            JSONObject().put("id", 2).put("type", "CLIPTextEncode")
                .put("widgets_values", org.json.JSONArray(listOf("watercolor town"))),
            JSONObject().put("id", 3).put("type", "KSampler")
                .put("inputs", org.json.JSONArray(listOf(
                    JSONObject().put("name", "positive").put("link", 10)
                ))),
            JSONObject().put("id", 4).put("type", "CLIPTextEncode")
                .put("widgets_values", org.json.JSONArray(listOf("low quality")))
        )))
        wf.put("links", org.json.JSONArray(listOf(
            org.json.JSONArray(listOf(10, 2, 0, 3, 0))
        )))
        val det = LocalGenMeta.detectFromMap(mapOf("workflow" to wf.toString()))
        assertNotNull(det)
        assertEquals("watercolor town", det!!.prompt)
        assertEquals("anime_v2", det.model)
    }

    @Test
    fun unknownTextReturnsNull() {
        assertTrue(LocalGenMeta.detectFromMap(mapOf("Software" to "Photoshop")) == null)
    }
}
