package `in`.satishyadav.iscanner.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentModelTest {

    @Test
    fun `DocumentTitleGenerator produces sequential Document01, Document02 titles`() {
        assertEquals("Document01", DocumentTitleGenerator.nextTitle(emptyList()))
        assertEquals("Document02", DocumentTitleGenerator.nextTitle(listOf("Document01")))
        assertEquals(
            "Document10",
            DocumentTitleGenerator.nextTitle(listOf("Document01", "Document09", "Custom Note"))
        )
    }

    @Test
    fun `CropQuadCodec roundtrips 4 normalized coordinates and falls back on malformed JSON`() {
        val quad = listOf(
            NormalizedPoint(0.05f, 0.10f),
            NormalizedPoint(0.95f, 0.08f),
            NormalizedPoint(0.92f, 0.96f),
            NormalizedPoint(0.04f, 0.90f)
        )
        val encoded = CropQuadCodec.encode(quad)
        assertEquals(quad, CropQuadCodec.decode(encoded))
        assertEquals(CropQuadCodec.DEFAULT_QUAD, CropQuadCodec.decode("invalid-json"))
    }
}
