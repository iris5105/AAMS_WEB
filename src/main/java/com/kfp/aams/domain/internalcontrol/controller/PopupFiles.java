package com.kfp.aams.domain.internalcontrol.controller;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.kfp.aams.domain.internalcontrol.controller.CompCheckFileController.Entry;

@RequiredArgsConstructor
final class PopupFiles {
    private final JdbcTemplate jdbc;
    private static final int MAX_BYTES = 32 * 1024 * 1024;
    List<Entry> entries(String corp, String key) {
        if (key==null) return List.of();
        return jdbc.query("""
                SELECT file_seq,file_name,TO_CHAR(cre_dt,'YYYY-MM-DD HH24:MI'),LENGTH(load_file)
                  FROM popup_file WHERE corp_gr=? AND file_key=? ORDER BY file_seq
                """, (rs,n)->new Entry(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getLong(4)),corp,key);
    }

    String change(String corp,String key, Long remove,List<MultipartFile> files) throws IOException {
        if (remove!=null) {
            if (key==null || jdbc.update("DELETE FROM popup_file WHERE corp_gr=? AND file_key=? AND file_seq=?",
                    corp,key,remove)!=1) throw new ResponseStatusException(HttpStatus.CONFLICT);
        } else {
            if (files==null || files.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            if (key==null) key=UUID.randomUUID().toString().replace("-","");
            long next=jdbc.queryForObject("SELECT NVL(MAX(file_seq),0) FROM popup_file WHERE file_key=?", Long.class,key);
            for (var file:files) {
                String name=Objects.toString(file.getOriginalFilename(),"").replace('\\','/');
                name=name.substring(name.lastIndexOf('/')+1);
                if (name.isBlank() || name.equals(".") || name.equals("..") || name.length()>100 ||
                        name.chars().anyMatch(Character::isISOControl)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
                if (file.getSize()>MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                var bytes=new ByteArrayOutputStream();
                try (var zip=new ZipOutputStream(bytes); var input=file.getInputStream()) {
                    zip.putNextEntry(new ZipEntry(name));
                    input.transferTo(zip);
                }
                jdbc.update("INSERT INTO popup_file(corp_gr,file_key,file_seq,file_name,cre_dt,load_file) VALUES(?,?,?,?,SYSDATE,?)",
                        corp,key,++next,name,new org.springframework.jdbc.core.support.SqlBinaryValue(bytes.toByteArray()));
            }
        }
        return key;
    }

    ResponseEntity<byte[]> download(String corp,String key,long fileSeq) {
        var result=jdbc.query("SELECT file_name,load_file FROM popup_file WHERE corp_gr=? AND file_key=? AND file_seq=?",
                (rs,n)->{
                    String name=rs.getString(1);
                    var input=rs.getBinaryStream(2);
                    if (input==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
                    try (var zip=new ZipInputStream(input,Charset.forName("MS949"))) {
                        ZipEntry entry;
                        do { entry=zip.getNextEntry(); } while (entry!=null && entry.isDirectory());
                        if (entry==null) throw new IOException();
                        byte[] data=zip.readNBytes(MAX_BYTES+1);
                        if (data.length>MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                                .header("X-Content-Type-Options","nosniff").contentType(MediaType.APPLICATION_OCTET_STREAM)
                                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment()
                                        .filename(name,StandardCharsets.UTF_8).build().toString())
                                .body(data);
                    } catch (IOException ex) {
                        throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"첨부파일을 열 수 없습니다.",ex);
                    }
                },corp,key,fileSeq);
        if (result.size()!=1) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return result.getFirst();
    }
}
