package com.lethouse.agent.util;

import com.lethouse.common.exception.BusinessException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 上传文件真实类型校验：PDF 魔数、DOCX 结构、文本 UTF-8。
 */
public final class FileTypeValidator {

    private FileTypeValidator(){}
    public static void assertContentMatches(String ext,byte[] bytes){
        switch (ext){
            case "pdf"->assertPdf(bytes);
            case "docx"->assertDocx(bytes);
            case "md","txt"->assertText(bytes);
            default -> throw new BusinessException(400,"仅支持pdf/docx/md/txt格式");
        }
    }

    private static void assertPdf(byte[] b){
        if (b.length<5||b[0]!=0x25||b[1]!=0x50||b[2]!=0x44||b[3]!=0x46||b[4]!=0x2D) {
            throw new BusinessException(400,"文件内容不是有效的PDF（与扩展名不符）");
        }
    }

    private static void assertDocx(byte[] b){
        if (b.length<4||b[0]!=0x50||b[1]!=0x4B||b[2]!=0x03||b[3]!=0x04) {
            throw new BusinessException(400,"文件内容不是有效的DOCX（与拓展名不符）");
        }
        boolean hasWordDocument = false;
        try (ZipInputStream zis  =  new ZipInputStream(new ByteArrayInputStream(b))){
            ZipEntry entry;
            while((entry = zis.getNextEntry())!=null){
                if("word/document.xml".equals(entry.getName())){
                    hasWordDocument = true;
                    break;
                }
            }
        }catch (IOException e){
            throw new BusinessException(400,"DOCX 文件已损坏，无法解析");
        }
        if(!hasWordDocument){
            throw new BusinessException(400,"文件不是标准的DOCX文档（缺少word/document.xml文件）");
        }
    }


    /** 文本类：不允许 NUL 字节，且必须是合法 UTF-8 */
    private static void assertText(byte[] b){
        for (byte x : b) {
            if (x==0) {
                throw new BusinessException(400,"文件内容不是纯文本（与拓展名不符）");
            }
        }
        try {
            CharsetDecoder decoder  =  StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
            decoder.decode(ByteBuffer.wrap(b));
        }catch (CharacterCodingException e){
            throw new BusinessException(400,"文本文件不是合法的UTF-8编码，请转换后重试");
        }
    }
}
