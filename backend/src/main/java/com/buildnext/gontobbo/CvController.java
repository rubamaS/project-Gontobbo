package com.buildnext.gontobbo;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CvController {

    private static final long MAX_BYTES = 5 * 1024 * 1024;

    private final StudentRepository students;
    private final CvRepository cvs;

    public CvController(StudentRepository students, CvRepository cvs) {
        this.students = students;
        this.cvs = cvs;
    }

    // reads a PDF and returns the text inside it (nothing is saved)
    @PostMapping("/api/cv/extract")
    public Map<String, Object> extract(@RequestParam("file") MultipartFile file) {
        String text = readPdf(file);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fileName", file.getOriginalFilename());
        result.put("characters", text.length());
        result.put("text", text);
        return result;
    }

    // reads a PDF, creates the student if the email is new, and saves the CV text
    @PostMapping("/api/cv/upload")
    public Map<String, Object> upload(
            @RequestParam("name") String name,
            @RequestParam("email") String email,
            @RequestParam("file") MultipartFile file) {

        String cleanName = name.trim();
        String cleanEmail = email.trim().toLowerCase();
        if (cleanName.isEmpty() || !cleanEmail.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A name and a valid email are required");
        }

        String text = readPdf(file);

        Student student = students.findByEmail(cleanEmail)
                .orElseGet(() -> students.save(new Student(cleanName, cleanEmail)));
        Cv cv = cvs.save(new Cv(student.getId(), text));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", student.getId());
        result.put("cvId", cv.getId());
        result.put("characters", text.length());
        return result;
    }

    private String readPdf(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No file uploaded");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is too big (max 5 MB)");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF files are accepted");
        }

        String text;
        try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
            text = new PDFTextStripper().getText(doc).trim();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read this PDF");
        }
        if (text.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No text found in this PDF (is it a scanned image?)");
        }
        return text;
    }
}