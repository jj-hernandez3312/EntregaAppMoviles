package cl.duoc.vitairos.bitacora;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record Registro(
    @NotBlank @Pattern(regexp = "[a-zA-Z0-9-]{1,64}") String id,
    @NotNull @Min(1) @Max(5) Integer animo,
    @NotBlank @Pattern(regexp = "Ánimo|Sueño|Estrés|Energía|Relaciones") String dominio,
    @NotBlank @Size(min = 5, max = 300) String nota,
    @NotNull @Positive Long fechaMillis
) {}
