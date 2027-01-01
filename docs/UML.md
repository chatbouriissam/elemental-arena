# Elemental Arena — UML Class Diagram

Generated directly from the final source code under `src/arena/`.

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
        }
        class FighterRole {
            <<enumeration>>
            WARRIOR
            MAGE
            +getDisplayName() String
            +getMaxHp() int
            +getBaseAttack() int
        }
        class ElementalEffect {
            <<interface>>
            +apply(target Hero) String
            +isUsefulOn(target Hero) boolean
        }
        class FactionTheme {
            <<record>>
            +key() String
            +startButtonLabel() String
            +strikeDescription() String
            +primary() Rgb
            +dark() Rgb
            +trim() Rgb
            +glow() Rgb
            +hpBar() Rgb
            +accent() Rgb
            +cardBorder() Rgb
            +buttonBg() Rgb
            +buttonBorder() Rgb
            +skyTop() Rgb
            +horizon() Rgb
            +mountain() Rgb
            +ground() Rgb
            +ambientParticle() Rgb
            +risingParticles() boolean
        }
        class Weapon {
            -name String
            -faction Faction
            -baseAttack int
            -elementalEffect ElementalEffect
            +getName() String
            +getFaction() Faction
            +getBaseAttack() int
            +getElementalEffect() ElementalEffect
            +applySingleAttackEffect(target Hero) String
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
            +getHp() int
            +getMaxHp() int
            +isAlive() boolean
            +canAct() boolean
            +takeDamage(amount int) int
            +onTurnStart() List~String~
            +onTurnEnd() List~String~
        }
        class Hero {
            <<interface>>
            +getRole() FighterRole
            +getWeapon() Weapon
            +getAttack() int
            +getState() FighterState
            +setState(state FighterState) void
            +getStateName() String
            +isFreezeImmune() boolean
            +setFreezeImmune(immune boolean) void
            +hasSharpWeapon() boolean
            +hasShield() boolean
            +getTeamAttackCooldown() int
            +markTeamAttackUsed() void
            +tickTeamAttackCooldown() void
            +getBonusSummary() String
            +applyBurn(self Hero) String
            +applyFreeze(self Hero) String
            +onTurnStart(self Hero) List~String~
            +onTurnEnd(self Hero) List~String~
            +applyBurn() String
            +applyFreeze() String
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
            -members List~Hero~
            +addMember(member Hero) void
            +replaceMember(index int, replacement Hero) void
            +getMember(index int) Hero
            +getMembers() List~Hero~
            +size() int
            +getLivingCount() int
            +getLivingIndices() List~Integer~
            +getTotalAttack() int
            +getLivingSummary() String
            +tickTeamAttackCooldown() void
            +takeDamage(amount int) int
        }
    }

    namespace factory {
        class FactionFactory {
            <<interface>>
            +getFaction() Faction
            +createElementalEffect() ElementalEffect
            +getTheme() FactionTheme
            +createWarriorWeapon() Weapon
            +createMageWeapon() Weapon
            +createWarrior() Fighter
            +createMage() Fighter
        }
        class FireFactory {
            -BURN_EFFECT ElementalEffect$
            -THEME FactionTheme$
        }
        class IceFactory {
            -FREEZE_EFFECT ElementalEffect$
            -THEME FactionTheme$
        }
        class FactionRegistry {
            -FACTORIES Map~Faction, FactionFactory~$
            +register(factory FactionFactory)$ void
            +getFactory(faction Faction)$ FactionFactory
            +getTheme(faction Faction)$ FactionTheme
        }
    }

    namespace state {
        class FighterState {
            <<interface>>
            +getName() String
            +canAct() boolean
            +onTurnStart(self Hero) String
            +onTurnEnd(self Hero) String
            +applyBurn(self Hero) String
            +applyFreeze(self Hero) String
        }
        class NormalState
        class BurningState {
            +BURN_DAMAGE int$
            +INITIAL_TURNS int$
            -remainingTurns int
            +getRemainingTurns() int
        }
        class FrozenState
    }

    namespace decorator {
        class FighterDecorator {
            <<abstract>>
            #wrapped Hero
            +getWrapped() Hero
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

    namespace strategy {
        class AIStrategy {
            <<interface>>
            +getName() String
            +chooseAction(engine BattleEngine) GameAction
        }
        class RandomStrategy {
            -random Random
            +getName() String
            +chooseAction(engine BattleEngine) GameAction
        }
        class TacticalStrategy {
            -random Random
            +getName() String
            +chooseAction(engine BattleEngine) GameAction
        }
    }

    namespace game {
        class BattleEngine {
            -random Random
            -playerTeam Team
            -computerTeam Team
            -playerTurn boolean
            -turnNumber int
            -gameOver boolean
            -winner Team
            -battleLog List~String~
            +createFactory(faction Faction)$ FactionFactory
            +startNewMatch(playerFaction Faction) void
            +startNewMatch(playerFaction Faction, boolean playerStarts) void
            +executeAction(action GameAction) void
            +isActionAllowed(actorIndex int, type ActionType) boolean
            +getLegalActions() List~GameAction~
        }
        class ComputerAI {
            -strategy AIStrategy
            +getStrategy() AIStrategy
            +setStrategy(strategy AIStrategy) void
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
        class UiState
        class ThemeColors {
            +themeOf(faction Faction)$ FactionTheme
            +toColor(rgb Rgb)$ Color
            +toColor(rgb Rgb, alpha int)$ Color
        }
        class ArenaCanvas {
            -screenMode ScreenMode
            -inputPhase InputPhase
            -engine BattleEngine
            -computerAI ComputerAI
            -animator ArenaAnimator
            -hud ArenaHud
            -overlays ArenaOverlays
            -input ArenaInputController
            -loopTimer Timer
        }
        class ArenaAnimator
        class ArenaHud
        class ArenaOverlays
        class ArenaInputController
        class HeroRenderer {
            +drawHero(g Graphics2D, hero Hero, ...)$ void
            +drawOverheadHud(g Graphics2D, hero Hero, ...)$ void
            +drawActionIcon(g Graphics2D, type ActionType, faction Faction, ...)$ void
        }
    }

    Combatant <|-- Hero
    Combatant <|.. Team
    Team o-- "0..*" Hero : members

    Hero <|.. Fighter
    Hero <|.. FighterDecorator
    FighterDecorator o-- Hero : wrapped
    FighterDecorator <|-- SharpWeaponDecorator
    FighterDecorator <|-- ShieldDecorator

    FactionFactory <|.. FireFactory
    FactionFactory <|.. IceFactory
    FactionRegistry o-- "2" FactionFactory
    FireFactory ..> Fighter : creates
    FireFactory ..> Weapon : creates
    FireFactory ..> FactionTheme : supplies
    FireFactory ..> ElementalEffect : supplies
    IceFactory ..> Fighter : creates
    IceFactory ..> Weapon : creates
    IceFactory ..> FactionTheme : supplies
    IceFactory ..> ElementalEffect : supplies

    FighterState <|.. NormalState
    FighterState <|.. BurningState
    FighterState <|.. FrozenState
    Fighter o-- FighterState : state

    Fighter --> Faction
    Fighter --> FighterRole
    Fighter --> Weapon
    Weapon --> Faction
    Weapon --> ElementalEffect
    GameAction --> ActionType

    AIStrategy <|.. RandomStrategy
    AIStrategy <|.. TacticalStrategy
    ComputerAI o-- AIStrategy

    BattleEngine o-- "2" Team
    BattleEngine ..> FactionRegistry : resolves factory
    BattleEngine ..> FactionFactory : uses
    BattleEngine ..> SharpWeaponDecorator : wraps
    BattleEngine ..> ShieldDecorator : wraps
    BattleEngine ..> GameAction : executes
    ConsoleGame ..> BattleEngine : drives
    ConsoleGame ..> ComputerAI : uses

    ElementalArenaFrame *-- ArenaCanvas
    ArenaCanvas *-- ArenaAnimator
    ArenaCanvas *-- ArenaHud
    ArenaCanvas *-- ArenaOverlays
    ArenaCanvas *-- ArenaInputController
    ArenaCanvas --> BattleEngine : drives
    ArenaCanvas --> ComputerAI : uses
    ArenaCanvas ..> HeroRenderer : renders
    ArenaCanvas ..> ThemeColors : converts themes
    ThemeColors ..> FactionRegistry : reads theme
    HeroRenderer ..> Hero : renders
```
