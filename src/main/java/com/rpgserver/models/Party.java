package com.rpgserver.models;

import java.util.*;

// 파티 데이터 모델
public class Party {
    private final String id;
    private UUID leader;
    private final Set<UUID> members;
    private final Set<UUID> pendingInvites;
    private static final int MAX_SIZE = 5;

    public Party(String id, UUID leader) {
        this.id = id;
        this.leader = leader;
        this.members = new LinkedHashSet<>();
        this.pendingInvites = new HashSet<>();
        this.members.add(leader);
    }

    public boolean addMember(UUID uuid) {
        if (members.size() >= MAX_SIZE) return false;
        pendingInvites.remove(uuid);
        return members.add(uuid);
    }

    public boolean removeMember(UUID uuid) {
        if (uuid.equals(leader) && members.size() > 1) {
            // 리더가 나가면 다음 멤버에게 리더 위임
            UUID nextLeader = members.stream()
                .filter(m -> !m.equals(uuid))
                .findFirst().orElse(null);
            if (nextLeader != null) leader = nextLeader;
        }
        return members.remove(uuid);
    }

    public boolean isFull() { return members.size() >= MAX_SIZE; }

    public String getId() { return id; }
    public UUID getLeader() { return leader; }
    public Set<UUID> getMembers() { return Collections.unmodifiableSet(members); }
    public Set<UUID> getPendingInvites() { return pendingInvites; }
    public int getSize() { return members.size(); }
    public static int getMaxSize() { return MAX_SIZE; }
}
