/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.hyperledger.fabric.samples;

import java.util.Objects;

import org.hyperledger.fabric.contract.annotation.DataType;
import org.hyperledger.fabric.contract.annotation.Property;

import com.owlike.genson.annotation.JsonProperty;

@DataType()
public final class Owner {

    @Property()
    private String Org;

    @Property()
    private String User;

    public Owner(){
        this.Org="";
        this.User="";
    }

    public Owner(@JsonProperty("Org") final String Org, @JsonProperty("User") final String User) {
        this.Org = Org;
        this.User = User;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }

        if ((obj == null) || (getClass() != obj.getClass())) {
            return false;
        }

        Owner other = (Owner) obj;

        return Objects.deepEquals(
                new String[] {getOrg(), getUser()},
                new String[] {other.getOrg(), other.getUser()}
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(getOrg(), getUser());
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "@" + Integer.toHexString(hashCode()) + " [Organization=" + Org + ", user="
                + User + "]";
    }

    public String getOrg() {
        return Org;
    }

    public void setOrg(String org) {
        Org = org;
    }

    public String getUser() {
        return User;
    }

    public void setUser(String user) {
        User = user;
    }
}
