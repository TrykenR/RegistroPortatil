package co.edu.uniguajira.autogestion.modelo;

import java.time.LocalDateTime;

public class HistorialAcceso {

    public static final int ORIGEN_ONLINE = 1;
    public static final int ORIGEN_OFFLINE_SINCRONIZADO = 2;

    private long idRegistro;
    private int idDispositivo;
    private int idTipoMovimiento;
    private int idOrigen;
    private LocalDateTime fechaHoraEvento;
    private LocalDateTime fechaHoraSincronizado;

    public HistorialAcceso() { }

    public long getIdRegistro()       { return idRegistro; }
    public void setIdRegistro(long v) { this.idRegistro = v; }

    public int getIdDispositivo()       { return idDispositivo; }
    public void setIdDispositivo(int v) { this.idDispositivo = v; }

    public int getIdTipoMovimiento()       { return idTipoMovimiento; }
    public void setIdTipoMovimiento(int v) { this.idTipoMovimiento = v; }

    public int getIdOrigen()       { return idOrigen; }
    public void setIdOrigen(int v) { this.idOrigen = v; }

    public LocalDateTime getFechaHoraEvento()       { return fechaHoraEvento; }
    public void setFechaHoraEvento(LocalDateTime v) { this.fechaHoraEvento = v; }

    public LocalDateTime getFechaHoraSincronizado()       { return fechaHoraSincronizado; }
    public void setFechaHoraSincronizado(LocalDateTime v) { this.fechaHoraSincronizado = v; }
}
