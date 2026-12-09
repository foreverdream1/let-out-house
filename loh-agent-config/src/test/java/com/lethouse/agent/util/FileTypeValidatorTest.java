package com.lethouse.agent.util;

import com.lethouse.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("文件真实类型校验")
class FileTypeValidatorTest {

    @Test
    void pdf_合法内容通过() {
        byte[] pdf = "%PDF-1.7\n1 0 obj\n<<>>\nendobj".getBytes(StandardCharsets.UTF_8);
        assertThatCode(() -> FileTypeValidator.assertContentMatches("pdf", pdf))
                .doesNotThrowAnyException();
    }

    @Test
    void pdf_随机字节改名被拒() {
        byte[] fake  =  {0x47, 0x49, 0x46, 0x38, 0x39, 0x61};   // "GIF89a"
        assertThatThrownBy(() -> FileTypeValidator.assertContentMatches("pdf", fake))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PDF")
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(400));
    }

    @Test
    void docx_合法zip含word文档通过() throws Exception {
        assertThatCode(() -> FileTypeValidator.assertContentMatches("docx", validDocx()))
                .doesNotThrowAnyException();
    }

    @Test
    void docx_普通zip改名被拒() throws Exception {
        byte[] plainZip = zip("hello.txt", "not a word file");
        assertThatThrownBy(() -> FileTypeValidator.assertContentMatches("docx", plainZip))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("word/document.xml");
    }

    @Test
    void markdown_utf8通过() {
        byte[] md = "# 标题\n\n中文内容".getBytes(StandardCharsets.UTF_8);
        assertThatCode(() -> FileTypeValidator.assertContentMatches("md", md))
                .doesNotThrowAnyException();
    }

    @Test
    void markdown_GBK被拒() {
        byte[] gbk = "中文内容".getBytes(Charset.forName("GBK"));
        assertThatThrownBy(() -> FileTypeValidator.assertContentMatches("md", gbk))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("UTF-8");
    }

    @Test
    void txt_含NUL字节被拒() {
        byte[] withNul  =  {'a', 0, 'b'};
        assertThatThrownBy(() -> FileTypeValidator.assertContentMatches("txt", withNul))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("纯文本");
    }

    @Test
    void 未知扩展名被拒() {
        assertThatThrownBy(() -> FileTypeValidator.assertContentMatches("exe", new byte[]{1, 2}))
                .isInstanceOf(BusinessException.class);
    }

    // ---------- helpers ----------

    private static byte[] validDocx() throws Exception {
        ByteArrayOutputStream bos  =  new ByteArrayOutputStream();
        try (ZipOutputStream zos  =  new ZipOutputStream(bos)) {
            zos.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zos.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return bos.toByteArray();
    }

    private static byte[] zip(String entryName, String content) throws Exception {
        ByteArrayOutputStream bos  =  new ByteArrayOutputStream();
        try (ZipOutputStream zos  =  new ZipOutputStream(bos)) {
            zos.putNextEntry(new ZipEntry(entryName));
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return bos.toByteArray();
    }
}
