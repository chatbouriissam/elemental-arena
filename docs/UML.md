# Elemental Arena — UML Class Diagram

This Mermaid diagram matches the real packages, class names, key fields, and methods in `src/arena/`.

```mermaid
classDiagram
    direction TB

    namespace model {
        class Faction {
            <<enumeration>>
            FIRE
            ICE
            +getDisplayName() String
            +opposite() Faction
            +applyElementalEffect(target Combatant)* String
        }
        class FighterRole {
            <<enumeration>>
            WARRIOR
            MAGE
            +getDisplayName() String
            +getMaxHp() int
            +getBaseAttack() int
        }
        class Weapon {
            -name String
            -faction Faction
            -baseAttack int
            +getName() String
            +getFaction() Faction
            +getBaseAttack() int
            +applySingleAttackEffect(target Combatant) String
        }
        class ActionType {
            <<enumeration>>
            SINGLE_ATTACK
            TEAM_ATTACK
            SHARP_WEAPON
            SHIELD
            +getDisplayName() String
        }
        class GameAction {
            <<record>>
            +actorIndex() int
            +type() ActionType
            +targetIndex() int
            +singleAttack(actorIndex int, targetIndex int)$ GameAction
            +teamAttack(actorIndex int)$ GameAction
            +sharpWeapon(actorIndex int)$ GameAction
            +shield(actorIndex int)$ GameAction
        }
    }

    namespace composite {
        class Combatant {
            <<interface>>
            +getName() String
            +getFaction() Faction
            +getRole() FighterRole
            +getWeapon() Weapon
            +getHp() int
            +getMaxHp() int
            +getAttack() int
            +isAlive() boolean
            +canAct() boolean
            +takeDamage(amount int) int
            +applyBurn(self Combatant) String
            +applyFreeze(self Combatant) String
            +onTurnStart(self Combatant) List~String~
            +onTurnEnd(self Combatant) List~String~
            +getState() FighterState
            +setState(state FighterState) void
            +getStateName() String
            +isFreezeImmune() boolean
            +setFreezeImmune(immune boolean) void
            +hasSharpWeapon() boolean
            +hasShield() boolean
            +hasUsedTeamAttack() boolean
            +getTeamAttackCooldown() int
            +markTeamAttackUsed() void
            +tickTeamAttackCooldown() void
            +getBonusSummary() String
        }
        class Fighter {
            +TEAM_ATTACK_COOLDOWN int$
            -name String
            -faction Faction
            -role FighterRole
            -weapon Weapon
            -maxHp int
            -hp int
            -state FighterState
            -teamAttackCooldown int
            -teamAttackUsedThisTurn boolean
            -freezeImmune boolean
            +takeDamage(amount int) int
            +canAct() boolean
            +tickTeamAttackCooldown() void
        }
        class Team {
            -name String
            -faction Faction
            -members List~Combatant~
            +addMember(member Combatant) void
            +replaceMember(index int, replacement Combatant) void
            +getMember(index int) Combatant
            +getMembers() List~Combatant~
            +getLivingCount() int
            +getLivingIndices() List~Integer~
            +takeDamage(amount int) int
            +getTeamAttackCooldown() int
            +tickTeamAttackCooldown() void
        }
    }

    namespace factory {
        class FactionFactory {
            <<interface>>
            +getFaction() Faction
            +createWarriorWeapon() Weapon
            +createMageWeapon() Weapon
            +createWarrior() Fighter
            +createMage() Fighter
        }
        class FireFactory {
            +getFaction() Faction
            +createWarriorWeapon() Weapon
            +createMageWeapon() Weapon
            +createWarrior() Fighter
            +createMage() Fighter
        }
        class IceFactory {
            +getFaction() Faction
            +createWarriorWeapon() Weapon
            +createMageWeapon() Weapon
            +createWarrior() Fighter
            +createMage() Fighter
        }
    }

    namespace state {
        class FighterState {
            <<interface>>
            +getName() String
            +canAct() boolean
            +onTurnStart(self Combatant) String
            +onTurnEnd(self Combatant) String
            +applyBurn(self Combatant) String
            +applyFreeze(self Combatant) String
        }
        class NormalState {
            +getName() String
            +canAct() boolean
            +onTurnEnd(self Combatant) String
        }
        class BurningState {
            +BURN_DAMAGE int$
            +INITIAL_TURNS int$
            -remainingTurns int
            +getRemainingTurns() int
            +onTurnStart(self Combatant) String
        }
        class FrozenState {
            +getName() String
            +canAct() boolean
            +onTurnEnd(self Combatant) String
        }
    }

    namespace decorator {
        class FighterDecorator {
            <<abstract>>
            #wrapped Combatant
            +getWrapped() Combatant
            #appendBonus(existing String, bonus String) String
        }
        class SharpWeaponDecorator {
            +ATTACK_BONUS int$
            +getAttack() int
            +hasSharpWeapon() boolean
        }
        class ShieldDecorator {
            +DAMAGE_REDUCTION int$
            +takeDamage(amount int) int
            +hasShield() boolean
        }
    }

    namespace game {
        class BattleEngine {
            -playerTeam Team
            -computerTeam Team
            -playerTurn boolean
            -turnNumber int
            -gameOver boolean
            -winner Team
            -battleLog List~String~
            +createFactory(faction Faction)$ FactionFactory
            +startNewMatch(playerFaction Faction) void
            +executeAction(action GameAction) void
            +isActionAllowed(actorIndex int, type ActionType) boolean
            +getLegalActions() List~GameAction~
        }
        class ComputerAI {
            -random Random
            +chooseAction(engine BattleEngine) GameAction
        }
        class ConsoleGame {
            +main(args String[])$ void
        }
    }

    namespace ui {
        class ElementalArenaFrame {
            +main(args String[])$ void
        }
        class ArenaCanvas {
            -screenMode ScreenMode
            -inputPhase InputPhase
            -engine BattleEngine
            -computerAI ComputerAI
            -activeAnim ActiveAnimation
            -loopTimer Timer
            #paintComponent(g0 Graphics) void
        }
        class HeroRenderer {
            -STATUS_PAINTERS Map~String, StatusIconPainter~$
            -STATUS_OVERLAYS Map~String, OverlayPainter~$
            +drawHero(g Graphics2D, hero Combatant, cx double, footY double, scale double, ...)$ void
            +drawOverheadHud(g Graphics2D, hero Combatant, cx double, topY double, scale double, ...)$ void
            +drawActionIcon(g Graphics2D, type ActionType, faction Faction, ...)$ void
        }
    }

    Combatant <|.. Fighter
    Combatant <|.. Team
    Team o-- "0..*" Combatant : members

    Combatant <|.. FighterDecorator
    FighterDecorator o-- Combatant : wrapped
    FighterDecorator <|-- SharpWeaponDecorator
    FighterDecorator <|-- ShieldDecorator

    FactionFactory <|.. FireFactory
    FactionFactory <|.. IceFactory
    FireFactory ..> Fighter : creates
    FireFactory ..> Weapon : creates
    IceFactory ..> Fighter : creates
    IceFactory ..> Weapon : creates

    FighterState <|.. NormalState
    FighterState <|.. BurningState
    FighterState <|.. FrozenState
    Fighter o-- FighterState : state

    Fighter --> Faction
    Fighter --> FighterRole
    Fighter --> Weapon
    Weapon --> Faction
    GameAction --> ActionType

    BattleEngine o-- "2" Team : player / computer
    BattleEngine ..> FactionFactory : uses
    BattleEngine ..> SharpWeaponDecorator : wraps
    BattleEngine ..> ShieldDecorator : wraps
    BattleEngine ..> GameAction : executes
    ComputerAI ..> BattleEngine : reads legal actions
    ConsoleGame ..> BattleEngine : drives
    ConsoleGame ..> ComputerAI : uses

    ElementalArenaFrame *-- ArenaCanvas : hosts
    ArenaCanvas --> BattleEngine : drives
    ArenaCanvas --> ComputerAI : uses
    ArenaCanvas ..> HeroRenderer : renders
    HeroRenderer ..> Combatant : renders
```
