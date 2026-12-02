package cl.duoc.vitairos.agenda;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record Cita(
    @NotBlank @Pattern(regexp = "[a-zA-Z0-9-]{1,64}") String id,
    @NotNull @Min(1) @Max(4) Integer profesionalId,
    @NotBlank @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") String fecha,
    @NotBlank @Pattern(regexp = "[0-9]{2}:[0-9]{2}") String hora,
    @NotBlank @Size(min = 5, max = 120) String motivo,
    @NotNull Estado estado,
    @NotNull @Positive Long creadaMillis,
    @NotNull Boolean recordatorio
) {
    public enum Estado { PENDIENTE, CONFIRMADA, CANCELADA }
}
