/*
 * SPDX-License-Identifier: Apache-2.0
 */


import java.util.Objects;

public final class Basil {

    private String QrCode;
    private Owner Owner;
    private String ExtraInfo;

    public Basil() {
        this.QrCode = "";
        this.Owner = new Owner();
        this.ExtraInfo = "";
    }

    public Basil(final String QrCode, final Owner Owner, 
                final String ExtraInfo) {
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
