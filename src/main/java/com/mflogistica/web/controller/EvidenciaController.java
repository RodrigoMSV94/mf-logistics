package com.mflogistica.web.controller;

import com.mflogistica.infrastructure.service.RepartoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/evidencias/imagen")
public class EvidenciaController {

    private final RepartoService reparto;

    public EvidenciaController(RepartoService reparto) {
        this.reparto = reparto;
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> imagen(@PathVariable Long id) {
        var evidence = reparto.solicitud(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(evidence.getContentType()));
        headers.setContentDisposition(ContentDisposition.inline().filename(evidence.getNombreArchivo()).build());
        headers.setCacheControl("no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(evidence.getFoto());
    }
}
