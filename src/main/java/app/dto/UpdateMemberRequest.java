package app.dto;

import app.domain.MembershipType;

public record UpdateMemberRequest(
        String name,
        MembershipType membershipType)
{
    public boolean isEmpty(){
        return name == null && membershipType == null;
    }
}
