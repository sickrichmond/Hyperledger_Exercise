/*
 * SPDX-License-Identifier: Apache-2.0
 */



import java.util.Objects;

public final class BasilLeg {

    private long Timestamp;
    private String GpsPosition;
    private Basil Basil;

    // Costruttore completo
    public BasilLeg(final long Timestamp,
                    final String GpsPosition,
                    final Basil Basil) {
        this.Timestamp = Timestamp;
        this.GpsPosition = GpsPosition;
        this.Basil = Basil;
    }

    // Costruttore di default
    public BasilLeg() {
        this.Timestamp = 0L;
        this.GpsPosition = "";
        this.Basil = new Basil();
    }

    public long getTimestamp() {
        return Timestamp;
    }

    public void setTimestamp(long timestamp) {
        Timestamp = timestamp;
    }

    public String getGpsPosition() {
        return GpsPosition;
    }

    public void setGpsPosition(String gpsPosition) {
        GpsPosition = gpsPosition;
    }

    public Basil getBasil() {
        return Basil;
    }

    public void setBasil(Basil basil) {
        Basil = basil;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTimestamp(), getGpsPosition());
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + " [Timestamp=" + Timestamp +
               ", GpsPosition=" + GpsPosition +
               ", BasilQr=" + (Basil != null ? Basil.getQrCode() : "null") + "]";
    }
}
