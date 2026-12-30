package arena.composite;

import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Composite class of the Composite pattern representing a team of combatants.
 * Calling {@link #takeDamage(int)} on a team propagates the damage to every living member,
 * allowing team attacks to use the {@link Combatant} interface directly.
 */
public class Team implements Combatant {
    private final String name;
    private final Faction faction;
    private final List<Combatant> members = new ArrayList<>();

    public Team(String name, Faction faction) {
        this.name = name;
        this.faction = faction;
    }

    public void addMember(Combatant member) {
        members.add(member);
    }

    public void replaceMember(int index, Combatant replacement) {
        members.set(index, replacement);
    }

    public Combatant getMember(int index) {
        return members.get(index);
    }

    public List<Combatant> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public int size() {
        return members.size();
    }

    public int getLivingCount() {
        int count = 0;
        for (Combatant member : members) {
            if (member.isAlive()) {
                count++;
            }
        }
        return count;
    }

    public List<Integer> getLivingIndices() {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i).isAlive()) {
                indices.add(i);
            }
        }
        return indices;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Faction getFaction() {
        return faction;
    }

    @Override
    public FighterRole getRole() {
        return null;
    }

    @Override
    public Weapon getWeapon() {
        return null;
    }

    @Override
    public int getHp() {
        int total = 0;
        for (Combatant member : members) {
            if (member.isAlive()) {
                total += member.getHp();
            }
        }
        return total;
    }

    @Override
    public int getMaxHp() {
        int total = 0;
        for (Combatant member : members) {
            total += member.getMaxHp();
        }
        return total;
    }

    @Override
    public int getAttack() {
        int total = 0;
        for (Combatant member : members) {
            if (member.isAlive()) {
                total += member.getAttack();
            }
        }
        return total;
    }

    @Override
    public boolean isAlive() {
        for (Combatant member : members) {
            if (member.isAlive()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canAct() {
        for (Combatant member : members) {
            if (member.isAlive() && member.canAct()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int takeDamage(int amount) {
        int totalActual = 0;
        for (Combatant member : members) {
            if (member.isAlive()) {
                totalActual += member.takeDamage(amount);
            }
        }
        return totalActual;
    }

    @Override
    public String applyBurn(Combatant self) {
        List<String> messages = new ArrayList<>();
        for (Combatant member : members) {
            if (member.isAlive()) {
                String msg = member.applyBurn();
                if (msg != null && !msg.isEmpty()) {
                    messages.add(msg);
                }
            }
        }
        return String.join(" ", messages);
    }

    @Override
    public String applyFreeze(Combatant self) {
        List<String> messages = new ArrayList<>();
        for (Combatant member : members) {
            if (member.isAlive()) {
                String msg = member.applyFreeze();
                if (msg != null && !msg.isEmpty()) {
                    messages.add(msg);
                }
            }
        }
        return String.join(" ", messages);
    }

    @Override
    public List<String> onTurnStart(Combatant self) {
        List<String> messages = new ArrayList<>();
        for (Combatant member : members) {
            if (member.isAlive()) {
                messages.addAll(member.onTurnStart());
            }
        }
        return messages;
    }

    @Override
    public List<String> onTurnEnd(Combatant self) {
        List<String> messages = new ArrayList<>();
        for (Combatant member : members) {
            if (member.isAlive()) {
                messages.addAll(member.onTurnEnd());
            }
        }
        return messages;
    }

    @Override
    public FighterState getState() {
        return null;
    }

    @Override
    public void setState(FighterState state) {
        // Teams aggregate multiple fighters and do not hold a single FighterState.
    }

    @Override
    public String getStateName() {
        return getLivingCount() + "/" + members.size() + " alive";
    }

    @Override
    public boolean isFreezeImmune() {
        return false;
    }

    @Override
    public void setFreezeImmune(boolean immune) {
        for (Combatant member : members) {
            if (member.isAlive()) {
                member.setFreezeImmune(immune);
            }
        }
    }

    @Override
    public boolean hasSharpWeapon() {
        if (members.isEmpty()) {
            return false;
        }
        for (Combatant member : members) {
            if (!member.hasSharpWeapon()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean hasShield() {
        if (members.isEmpty()) {
            return false;
        }
        for (Combatant member : members) {
            if (!member.hasShield()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean hasUsedTeamAttack() {
        if (members.isEmpty()) {
            return false;
        }
        for (Combatant member : members) {
            if (member.isAlive() && !member.hasUsedTeamAttack()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getTeamAttackCooldown() {
        int minCooldown = Integer.MAX_VALUE;
        for (Combatant member : members) {
            if (member.isAlive()) {
                minCooldown = Math.min(minCooldown, member.getTeamAttackCooldown());
            }
        }
        return minCooldown == Integer.MAX_VALUE ? 0 : minCooldown;
    }

    @Override
    public void markTeamAttackUsed() {
        for (Combatant member : members) {
            member.markTeamAttackUsed();
        }
    }

    @Override
    public void tickTeamAttackCooldown() {
        for (Combatant member : members) {
            if (member.isAlive()) {
                member.tickTeamAttackCooldown();
            }
        }
    }

    @Override
    public String getBonusSummary() {
        return "";
    }

    @Override
    public String toString() {
        return name + " (" + getStateName() + ", " + getHp() + "/" + getMaxHp() + " HP)";
    }
}
