/*
 * SPDX-License-Identifier: Apache-2.0
 */


import java.util.Objects;

public final class Owner {

    private String Org;
    private String User;

    public Owner(){
        this.Org="";
        this.User="";
    }

    public Owner(final String Org, final String User) {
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
