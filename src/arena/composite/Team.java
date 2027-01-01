package arena.composite;

import arena.model.Faction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Composite class of the Composite pattern representing a team of {@link Hero} members.
 * Implements only the shared {@link Combatant} contract — no dummy fighter methods
 * and no {@code null} returns.
 */
public class Team implements Combatant {
    private final String name;
    private final Faction faction;
    private final List<Hero> members = new ArrayList<>();

    public Team(String name, Faction faction) {
        this.name = name;
        this.faction = faction;
    }

    public void addMember(Hero member) {
        members.add(member);
    }

    public void replaceMember(int index, Hero replacement) {
        members.set(index, replacement);
    }

    public Hero getMember(int index) {
        return members.get(index);
    }

    public List<Hero> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public int size() {
        return members.size();
    }

    public int getLivingCount() {
        int count = 0;
        for (Hero member : members) {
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

    public int getTotalAttack() {
        int total = 0;
        for (Hero member : members) {
            if (member.isAlive()) {
                total += member.getAttack();
            }
        }
        return total;
    }

    public String getLivingSummary() {
        return getLivingCount() + "/" + members.size() + " alive";
    }

    public void tickTeamAttackCooldown() {
        for (Hero member : members) {
            if (member.isAlive()) {
                member.tickTeamAttackCooldown();
            }
        }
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
    public int getHp() {
        int total = 0;
        for (Hero member : members) {
            if (member.isAlive()) {
                total += member.getHp();
            }
        }
        return total;
    }

    @Override
    public int getMaxHp() {
        int total = 0;
        for (Hero member : members) {
            total += member.getMaxHp();
        }
        return total;
    }

    @Override
    public boolean isAlive() {
        for (Hero member : members) {
            if (member.isAlive()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canAct() {
        for (Hero member : members) {
            if (member.isAlive() && member.canAct()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int takeDamage(int amount) {
        int totalActual = 0;
        for (Hero member : members) {
            if (member.isAlive()) {
                totalActual += member.takeDamage(amount);
            }
        }
        return totalActual;
    }

    @Override
    public List<String> onTurnStart() {
        List<String> messages = new ArrayList<>();
        for (Hero member : members) {
            if (member.isAlive()) {
                messages.addAll(member.onTurnStart());
            }
        }
        return messages;
    }

    @Override
    public List<String> onTurnEnd() {
        List<String> messages = new ArrayList<>();
        for (Hero member : members) {
            if (member.isAlive()) {
                messages.addAll(member.onTurnEnd());
            }
        }
        return messages;
    }

    @Override
    public String toString() {
        return name + " (" + getLivingSummary() + ", " + getHp() + "/" + getMaxHp() + " HP)";
    }
}
