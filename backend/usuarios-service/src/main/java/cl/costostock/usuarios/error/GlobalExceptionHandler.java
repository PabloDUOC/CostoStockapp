package cl.costostock.usuarios.error;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/** Todas las respuestas de error tienen el formato {"mensaje": "...", "codigo": "..."} que lee la app. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> api(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(cuerpo(e.getMessage(), e.getCodigo()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(cuerpo("JSON inválido.", null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(cuerpo("Correo ya registrado", "CORREO_DUPLICADO"));
    }

    private static Map<String, Object> cuerpo(String mensaje, String codigo) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mensaje", mensaje);
        m.put("codigo", codigo);
        return m;
    }
}
