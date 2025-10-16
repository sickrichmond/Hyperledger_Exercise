/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.hyperledger.fabric.samples;

import java.util.Objects;

import org.hyperledger.fabric.contract.annotation.DataType;
import org.hyperledger.fabric.contract.annotation.Property;

import com.owlike.genson.annotation.JsonProperty;

@DataType()
public final class Basil {

    @Property()
    private String QrCode;

    @Property()
    private Owner Owner;

    @Property()
    private String ExtraInfo;

    public Basil() {
        this.QrCode = "";
        this.Owner = new Owner();
        this.ExtraInfo = "";
    }

    public Basil(@JsonProperty("QrCode") final String QrCode, @JsonProperty("Owner") final Owner Owner, 
                @JsonProperty("ExtraInfo") final String ExtraInfo) {
        this.QrCode = QrCode;
        this.Owner = Owner;
        this.ExtraInfo = ExtraInfo;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getQrCode(), getOwner());
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "@" + Integer.toHexString(hashCode()) + " [QrCode=" + QrCode + ", owner=" + Owner.getUser() + 
        "at Organization: " + Owner.getOrg() + "]";
    }

    public String getQrCode() {
        return QrCode;
    }

    public void setQrCode(String qrCode) {
        QrCode = qrCode;
    }

    public Owner getOwner() {
        return Owner;
    }

    public void setOwner(Owner owner) {
        Owner = owner;
    }

    public String getExtraInfo() {
        return ExtraInfo;
    }

    public void setExtraInfo(String extraInfo) {
        ExtraInfo = extraInfo;
    }

}
