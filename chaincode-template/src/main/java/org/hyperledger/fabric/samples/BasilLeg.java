/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.hyperledger.fabric.samples;

import java.util.Objects;

import org.hyperledger.fabric.contract.annotation.DataType;
import org.hyperledger.fabric.contract.annotation.Property;

import com.owlike.genson.annotation.JsonProperty;

@DataType()
public final class BasilLeg {

    @Property()
    private long Timestamp;

    @Property()
    private String GpsPosition;

    @Property()
    private Basil Basil;

    // Costruttore completo
    public BasilLeg(@JsonProperty("Timestamp") final long Timestamp,
                    @JsonProperty("GpsPosition") final String GpsPosition,
                    @JsonProperty("Basil") final Basil Basil) {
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
