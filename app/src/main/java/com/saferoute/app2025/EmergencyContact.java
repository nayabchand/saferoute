package com.saferoute.app2025;

public class EmergencyContact {
    private String name;
    private String relationship;
    private String phone;
    private String avatarColor;
    private String contactId; // Firestore document ID
    private boolean isSystemContact = false;

    // Empty constructor for Firestore
    public EmergencyContact() {}

    // Constructor
    public EmergencyContact(String name, String relationship, String phone, String avatarColor) {
        this.name = name;
        this.relationship = relationship;
        this.phone = phone;
        this.avatarColor = avatarColor;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAvatarColor() { return avatarColor; }
    public void setAvatarColor(String avatarColor) { this.avatarColor = avatarColor; }

    public String getContactId() { return contactId; }
    public void setContactId(String contactId) { this.contactId = contactId; }

    public boolean isSystemContact() { return isSystemContact; }
    public void setSystemContact(boolean systemContact) { isSystemContact = systemContact; }

    // Helper method for avatar letter
    public String getAvatarLetter() {
        if (name != null && !name.isEmpty()) {
            return name.substring(0, 1).toUpperCase();
        }
        return "?";
    }
}