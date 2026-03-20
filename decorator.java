import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

interface Tower {
    String getName();
    int getDamage();
    double getFireRate();
    int getRange();
    void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog);
    String getUpgradeSummary();
}

class BasicTower implements Tower {
    @Override
    public String getName() {
        return "Torre b\u00e1sica";
    }

    @Override
    public int getDamage() {
        return 12;
    }

    @Override
    public double getFireRate() {
        return 1.0;
    }

    @Override
    public int getRange() {
        return 8;
    }

    @Override
    public void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog) {
        Enemy target = pickClosestEnemy(enemies);
        if (target == null) {
            combatLog.append("La torre no encontr\u00f3 enemigos en alcance.\n");
            return;
        }
        int damageApplied = target.takeDamage(getDamage());
        combatLog.append(getName())
                .append(" golpe\u00f3 al Enemigo#")
                .append(target.getId())
                .append(" por ")
                .append(damageApplied)
                .append(" de da\u00f1o.\n");
        if (!target.isAlive()) {
            context.addGold(10);
            context.addRelicControl(5);
            combatLog.append("Enemigo#").append(target.getId()).append(" fue destruido (+10 de oro).\n");
        }
    }

    protected Enemy pickClosestEnemy(List<Enemy> enemies) {
        Enemy target = null;
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive() || enemy.getDistanceToBase() > getRange()) {
                continue;
            }
            if (target == null || enemy.getDistanceToBase() < target.getDistanceToBase()) {
                target = enemy;
            }
        }
        return target;
    }

    @Override
    public String getUpgradeSummary() {
        return "Ninguna";
    }
}

/** Torre del rival (misma mec\u00e1nica base; el motor le aplica decoradores como al jugador). */
class RivalTower extends BasicTower {
    @Override
    public String getName() {
        return "Torre rival";
    }
}

abstract class TowerDecorator implements Tower {
    protected final Tower wrapped;

    protected TowerDecorator(Tower wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public String getName() {
        return wrapped.getName();
    }

    @Override
    public int getDamage() {
        return wrapped.getDamage();
    }

    @Override
    public double getFireRate() {
        return wrapped.getFireRate();
    }

    @Override
    public int getRange() {
        return wrapped.getRange();
    }

    @Override
    public void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog) {
        wrapped.onTick(context, enemies, combatLog);
    }

    @Override
    public String getUpgradeSummary() {
        return wrapped.getUpgradeSummary();
    }
}

class RapidFireDecorator extends TowerDecorator {
    public RapidFireDecorator(Tower wrapped) {
        super(wrapped);
    }

    @Override
    public double getFireRate() {
        return wrapped.getFireRate() + 0.6;
    }

    @Override
    public void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog) {
        wrapped.onTick(context, enemies, combatLog);
        Enemy extraTarget = findFirstInRange(enemies);
        if (extraTarget == null) {
            return;
        }
        int extraDamage = Math.max(1, getDamage() / 2);
        int applied = extraTarget.takeDamage(extraDamage);
        combatLog.append("Disparo extra de Disparo r\u00e1pido caus\u00f3 ")
                .append(applied)
                .append(" de da\u00f1o al Enemigo#")
                .append(extraTarget.getId())
                .append(".\n");
        if (!extraTarget.isAlive()) {
            context.addGold(10);
            context.addRelicControl(5);
            combatLog.append("Enemigo#").append(extraTarget.getId()).append(" fue destruido (+10 de oro).\n");
        }
    }

    private Enemy findFirstInRange(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive() && enemy.getDistanceToBase() <= getRange()) {
                return enemy;
            }
        }
        return null;
    }

    @Override
    public String getUpgradeSummary() {
        return wrapped.getUpgradeSummary() + " \u2192 Disparo r\u00e1pido";
    }
}

class FreezeDecorator extends TowerDecorator {
    private final Random random = new Random();

    public FreezeDecorator(Tower wrapped) {
        super(wrapped);
    }

    @Override
    public void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog) {
        wrapped.onTick(context, enemies, combatLog);
        Enemy target = findFirstInRange(enemies);
        if (target == null) {
            return;
        }
        if (random.nextDouble() <= 0.45) {
            target.applyFreeze(2);
            combatLog.append("Congelaci\u00f3n aplicada al Enemigo#")
                    .append(target.getId())
                    .append(" durante 2 ticks.\n");
        }
    }

    private Enemy findFirstInRange(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive() && enemy.getDistanceToBase() <= getRange()) {
                return enemy;
            }
        }
        return null;
    }

    @Override
    public String getUpgradeSummary() {
        return wrapped.getUpgradeSummary() + " \u2192 Congelaci\u00f3n";
    }
}

class ShieldBreakerDecorator extends TowerDecorator {
    public ShieldBreakerDecorator(Tower wrapped) {
        super(wrapped);
    }

    @Override
    public int getDamage() {
        return wrapped.getDamage() + 6;
    }

    @Override
    public int getRange() {
        return wrapped.getRange() + 2;
    }

    @Override
    public String getUpgradeSummary() {
        return wrapped.getUpgradeSummary() + " \u2192 Rompe escudos";
    }
}

class GoldGeneratorDecorator extends TowerDecorator {
    public GoldGeneratorDecorator(Tower wrapped) {
        super(wrapped);
    }

    @Override
    public void onTick(GameContext context, List<Enemy> enemies, StringBuilder combatLog) {
        wrapped.onTick(context, enemies, combatLog);
        context.addGold(2);
        combatLog.append("El generador de oro produjo +2 de oro.\n");
    }

    @Override
    public String getUpgradeSummary() {
        return wrapped.getUpgradeSummary() + " \u2192 Generador de oro";
    }
}

class Enemy {
    private final int id;
    private int health;
    private final int speed;
    private int distanceToBase;
    private int frozenTicks;

    Enemy(int id, int health, int speed, int distanceToBase) {
        this.id = id;
        this.health = health;
        this.speed = speed;
        this.distanceToBase = distanceToBase;
        this.frozenTicks = 0;
    }

    int getId() {
        return id;
    }

    int getDistanceToBase() {
        return distanceToBase;
    }

    int takeDamage(int damage) {
        int safeDamage = Math.max(0, damage);
        int before = health;
        health -= safeDamage;
        return Math.min(before, safeDamage);
    }

    boolean isAlive() {
        return health > 0;
    }

    void applyFreeze(int ticks) {
        frozenTicks = Math.max(frozenTicks, ticks);
    }

    boolean moveAndCheckIfReachedBase() {
        if (!isAlive()) {
            return false;
        }
        if (frozenTicks > 0) {
            frozenTicks--;
            return false;
        }
        distanceToBase -= speed;
        return distanceToBase <= 0;
    }

    String toJson() {
        return "{\"id\":" + id +
                ",\"health\":" + health +
                ",\"speed\":" + speed +
                ",\"distance\":" + distanceToBase +
                ",\"frozenTicks\":" + frozenTicks + "}";
    }
}

class GameContext {
    private int gold = 100;
    private int baseHealth = 100;
    private int rivalBaseHealth = 100;
    /** 0 = dominio rival, 100 = tuyo; 50 equilibrio en el cristal. */
    private int relicControl = 50;
    private int wave = 0;

    int getGold() {
        return gold;
    }

    void addGold(int amount) {
        gold = Math.max(0, gold + amount);
    }

    int getBaseHealth() {
        return baseHealth;
    }

    void damageBase(int amount) {
        baseHealth = Math.max(0, baseHealth - Math.max(0, amount));
    }

    int getRivalBaseHealth() {
        return rivalBaseHealth;
    }

    void damageRivalBase(int amount) {
        rivalBaseHealth = Math.max(0, rivalBaseHealth - Math.max(0, amount));
    }

    int getRelicControl() {
        return relicControl;
    }

    void addRelicControl(int delta) {
        relicControl = Math.max(0, Math.min(100, relicControl + delta));
    }

    int getWave() {
        return wave;
    }

    void nextWave() {
        wave++;
    }

    void reset() {
        gold = 100;
        baseHealth = 100;
        rivalBaseHealth = 100;
        relicControl = 50;
        wave = 0;
    }
}

class TowerDefenseEngine {
    private final Object lock = new Object();
    private final Random random = new Random();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final StringBuilder eventLog = new StringBuilder();

    private Tower tower = new BasicTower();
    private Tower rivalTower = new RivalTower();
    private final GameContext context = new GameContext();
    private final List<Enemy> enemies = new ArrayList<>();
    private int enemyIdSeed = 1;
    private boolean waveRunning = false;
    /** 0 en juego, 1 ganaste (base rival a 0), 2 perdiste (tu base a 0). */
    private int matchOutcome = 0;

    private static final int COST_RAPID = 30;
    private static final int COST_FREEZE = 35;
    private static final int COST_SHIELD = 25;
    private static final int COST_GOLD = 40;

    void tick() {
        synchronized (lock) {
            if (!waveRunning || matchOutcome != 0) {
                return;
            }
            if (context.getBaseHealth() <= 0 || context.getRivalBaseHealth() <= 0) {
                return;
            }
            spawnReinforcementIfNeeded();
            StringBuilder combat = new StringBuilder();
            tower.onTick(context, enemies, combat);
            applyCrystalStruggle(combat);
            moveEnemies(combat);
            removeDeadEnemies();
            if (combat.length() > 0) {
                appendLog(combat.toString().trim());
            }
            checkMatchEndAfterBases();
            if (enemies.isEmpty() && random.nextDouble() < 0.2 && matchOutcome == 0) {
                waveRunning = false;
                appendLog("Oleada " + context.getWave() + " completada.");
            }
        }
    }

    String startWave() {
        synchronized (lock) {
            if (matchOutcome != 0) {
                return "Partida terminada. Pulsa Reiniciar.";
            }
            if (context.getBaseHealth() <= 0 || context.getRivalBaseHealth() <= 0) {
                return "Partida terminada. Pulsa Reiniciar.";
            }
            if (waveRunning) {
                return "Ya hay una oleada en curso.";
            }
            context.nextWave();
            waveRunning = true;
            spawnInitialEnemiesForWave();
            maybeUpgradeRivalTower();
            appendLog("Oleada " + context.getWave() + " iniciada. \u00a1Dos torres luchan por el cristal central!");
            return "Oleada iniciada.";
        }
    }

    String applyUpgrade(String upgradeKey) {
        synchronized (lock) {
            String key = upgradeKey == null ? "" : upgradeKey.trim().toLowerCase(Locale.ROOT);
            switch (key) {
                case "rapid":
                    return buyUpgrade(COST_RAPID, "Disparo r\u00e1pido", () -> tower = new RapidFireDecorator(tower));
                case "freeze":
                    return buyUpgrade(COST_FREEZE, "Congelaci\u00f3n", () -> tower = new FreezeDecorator(tower));
                case "shield":
                    return buyUpgrade(COST_SHIELD, "Rompe escudos", () -> tower = new ShieldBreakerDecorator(tower));
                case "gold":
                    return buyUpgrade(COST_GOLD, "Generador de oro", () -> tower = new GoldGeneratorDecorator(tower));
                default:
                    return "Mejora desconocida.";
            }
        }
    }

    void reset() {
        synchronized (lock) {
            context.reset();
            tower = new BasicTower();
            rivalTower = new RivalTower();
            enemies.clear();
            enemyIdSeed = 1;
            waveRunning = false;
            matchOutcome = 0;
            eventLog.setLength(0);
            appendLog("Juego reiniciado.");
        }
    }

    String getStateJson() {
        synchronized (lock) {
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"gold\":").append(context.getGold()).append(",");
            sb.append("\"baseHealth\":").append(context.getBaseHealth()).append(",");
            sb.append("\"rivalBaseHealth\":").append(context.getRivalBaseHealth()).append(",");
            sb.append("\"relicControl\":").append(context.getRelicControl()).append(",");
            sb.append("\"matchOutcome\":").append(matchOutcome).append(",");
            sb.append("\"wave\":").append(context.getWave()).append(",");
            sb.append("\"waveRunning\":").append(waveRunning).append(",");
            sb.append("\"towerName\":\"").append(escapeJson(tower.getName())).append("\",");
            sb.append("\"towerDamage\":").append(tower.getDamage()).append(",");
            sb.append("\"towerFireRate\":").append(String.format(Locale.US, "%.2f", tower.getFireRate())).append(",");
            sb.append("\"towerRange\":").append(tower.getRange()).append(",");
            sb.append("\"upgrades\":\"").append(escapeJson(tower.getUpgradeSummary())).append("\",");
            sb.append("\"rivalTowerName\":\"").append(escapeJson(rivalTower.getName())).append("\",");
            sb.append("\"rivalTowerDamage\":").append(rivalTower.getDamage()).append(",");
            sb.append("\"rivalTowerFireRate\":").append(String.format(Locale.US, "%.2f", rivalTower.getFireRate())).append(",");
            sb.append("\"rivalTowerRange\":").append(rivalTower.getRange()).append(",");
            sb.append("\"rivalUpgrades\":\"").append(escapeJson(rivalTower.getUpgradeSummary())).append("\",");
            sb.append("\"enemies\":[");
            for (int i = 0; i < enemies.size(); i++) {
                sb.append(enemies.get(i).toJson());
                if (i < enemies.size() - 1) {
                    sb.append(",");
                }
            }
            sb.append("],");
            sb.append("\"log\":\"").append(escapeJson(eventLog.toString())).append("\"");
            sb.append("}");
            return sb.toString();
        }
    }

    private String buyUpgrade(int cost, String name, Runnable decoratorBuilder) {
        if (matchOutcome != 0) {
            return "Partida terminada. Pulsa Reiniciar.";
        }
        if (context.getGold() < cost) {
            return "No hay suficiente oro. Necesitas " + cost + ".";
        }
        context.addGold(-cost);
        decoratorBuilder.run();
        appendLog("Mejora aplicada: " + name + " (-" + cost + " de oro).");
        return name + " aplicada.";
    }

    /** Cristal central: t\u00fa lo empujas al matar enemigos; la torre rival lo tira hacia su lado. */
    private void applyCrystalStruggle(StringBuilder combat) {
        int rivalPush = 1 + rivalTower.getDamage() / 10 + (int) Math.ceil(rivalTower.getFireRate());
        context.addRelicControl(-rivalPush);
        int rc = context.getRelicControl();
        if (rc >= 68) {
            int dmg = Math.max(1, tower.getDamage() / 12);
            context.damageRivalBase(dmg);
        } else if (rc <= 32) {
            int dmg = Math.max(1, rivalTower.getDamage() / 12);
            context.damageBase(dmg);
        }
    }

    private void maybeUpgradeRivalTower() {
        if (random.nextDouble() > 0.36) {
            return;
        }
        Tower before = rivalTower;
        switch (random.nextInt(3)) {
            case 0:
                rivalTower = new RapidFireDecorator(rivalTower);
                break;
            case 1:
                rivalTower = new FreezeDecorator(rivalTower);
                break;
            default:
                rivalTower = new ShieldBreakerDecorator(rivalTower);
                break;
        }
        if (rivalTower != before) {
            appendLog("La torre rival recibi\u00f3 una mejora aleatoria (mismo patr\u00f3n Decorator).");
        }
    }

    private void checkMatchEndAfterBases() {
        if (matchOutcome != 0) {
            return;
        }
        if (context.getRivalBaseHealth() <= 0) {
            matchOutcome = 1;
            waveRunning = false;
            appendLog("\u00a1Base rival destruida! Ganaste la partida.");
            return;
        }
        if (context.getBaseHealth() <= 0) {
            matchOutcome = 2;
            waveRunning = false;
        }
    }

    private void spawnInitialEnemiesForWave() {
        int amount = 4 + context.getWave() * 2;
        for (int i = 0; i < amount; i++) {
            int health = 20 + context.getWave() * 6 + random.nextInt(8);
            int speed = 1 + random.nextInt(2);
            int distance = 14 + random.nextInt(12);
            enemies.add(new Enemy(enemyIdSeed++, health, speed, distance));
        }
    }

    private void spawnReinforcementIfNeeded() {
        if (random.nextDouble() <= 0.17) {
            int health = 22 + context.getWave() * 5 + random.nextInt(10);
            int speed = 1 + random.nextInt(2);
            int distance = 20 + random.nextInt(8);
            enemies.add(new Enemy(enemyIdSeed++, health, speed, distance));
            appendLog("Apareci\u00f3 un enemigo de refuerzo.");
        }
    }

    private void moveEnemies(StringBuilder combat) {
        for (Enemy enemy : enemies) {
            boolean reachedBase = enemy.moveAndCheckIfReachedBase();
            if (reachedBase && enemy.isAlive()) {
                context.damageBase(8);
                enemy.takeDamage(9999);
                combat.append("Enemigo#").append(enemy.getId()).append(" lleg\u00f3 a la base e infligi\u00f3 8 de da\u00f1o.\n");
            }
        }
        if (context.getBaseHealth() <= 0) {
            waveRunning = false;
            matchOutcome = 2;
            combat.append("Tu base fue destruida. Fin del juego.\n");
        }
    }

    private void removeDeadEnemies() {
        Iterator<Enemy> iterator = enemies.iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().isAlive()) {
                iterator.remove();
            }
        }
    }

    private void appendLog(String msg) {
        eventLog.append("[")
                .append(LocalTime.now().format(formatter))
                .append("] ")
                .append(msg)
                .append("\n");
        int maxChars = 6000;
        if (eventLog.length() > maxChars) {
            eventLog.delete(0, eventLog.length() - maxChars);
        }
    }

    private static String escapeJson(String text) {
        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}

public class decorator {
    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        TowerDefenseEngine engine = new TowerDefenseEngine();
        ScheduledExecutorService ticker = Executors.newSingleThreadScheduledExecutor();
        ticker.scheduleAtFixedRate(engine::tick, 0, 900, TimeUnit.MILLISECONDS);

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", new HomeHandler());
        server.createContext("/api/state", exchange -> sendJson(exchange, engine.getStateJson()));
        server.createContext("/api/action", new ActionHandler(engine));
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            ticker.shutdownNow();
        }));

        System.out.println("Juego de torres (patr\u00f3n Decorator) en http://localhost:" + PORT);
    }

    private static class HomeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String html =
                    "<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'><title>Juego de defensa de torres</title>" +
                            "<style>" +
                            "body{font-family:Segoe UI,Arial;margin:0;min-height:100vh;padding:20px;color:#4a1942;" +
                            "background:linear-gradient(165deg,#ffe0f0 0%,#fff0f7 45%,#f9d4e8 100%);background-attachment:fixed}" +
                            ".card{background:#fff;border-radius:12px;padding:14px;margin-bottom:12px;box-shadow:0 4px 12px rgba(0,0,0,.08);transition:all .2s ease}" +
                            ".grid{display:grid;grid-template-columns:repeat(5,minmax(110px,1fr));gap:10px}" +
                            ".stat{border-left:6px solid #94a3b8}" +
                            ".ok{border-left-color:#16a34a}.warn{border-left-color:#f59e0b}.dangerStat{border-left-color:#dc2626}" +
                            ".hint{font-size:14px;color:#374151}.big{font-size:22px;font-weight:700}" +
                            ".status{display:inline-block;padding:3px 8px;border-radius:999px;font-size:12px;font-weight:700}" +
                            ".status-ok{background:#dcfce7;color:#166534}.status-warn{background:#fef3c7;color:#92400e}.status-danger{background:#fee2e2;color:#991b1b}" +
                            "button{padding:10px 12px;border:0;border-radius:8px;background:#7c3aed;color:#fff;margin:4px;cursor:pointer;transition:transform .12s ease,opacity .2s ease}" +
                            "button:hover{background:#6d28d9;transform:translateY(-1px)}button:disabled{opacity:.5;cursor:not-allowed}" +
                            ".primary{background:#2563eb}.primary:hover{background:#1d4ed8}.danger{background:#dc2626}.danger:hover{background:#b91c1c}" +
                            ".pulse{animation:pulse .35s ease}@keyframes pulse{0%{transform:scale(1)}50%{transform:scale(1.03)}100%{transform:scale(1)}}" +
                            ".flash{animation:flash .4s ease}@keyframes flash{0%{background:#fee2e2}100%{background:#fff}}" +
                            "pre{background:#111827;color:#d1fae5;padding:12px;border-radius:8px;max-height:240px;overflow:auto}" +
                            ".relicLabels{display:flex;justify-content:space-between;font-size:12px;color:#6b21a8;margin-bottom:6px;font-weight:600}" +
                            ".relicBar{position:relative;height:20px;border-radius:10px;background:#f3e8ff;overflow:hidden;border:2px solid #ddd6fe}" +
                            ".relicFill{position:relative;height:100%;width:50%;background:linear-gradient(90deg,#7c3aed,#db2777);transition:width .28s ease}" +
                            ".relicFill::after{content:'';position:absolute;inset:0;background:linear-gradient(110deg,transparent 40%,rgba(255,255,255,.45) 50%,transparent 60%);animation:shimmer 2.2s ease-in-out infinite}" +
                            "@keyframes shimmer{0%{transform:translateX(-100%)}100%{transform:translateX(100%)}}" +
                            ".duel{display:grid;grid-template-columns:1fr 1fr;gap:12px}" +
                            ".towerPanel{display:flex;gap:16px;align-items:flex-start}" +
                            ".towerIcon{flex-shrink:0;line-height:0;display:block;filter:drop-shadow(0 6px 12px rgba(30,64,175,.4));transform-origin:center bottom}" +
                            ".towerIcon svg{overflow:visible}" +
                            ".towerIcon.player{animation:floatY 2.8s ease-in-out infinite}" +
                            ".towerIcon.rival{animation:floatY 2.8s ease-in-out .6s infinite;filter:drop-shadow(0 6px 12px rgba(190,24,93,.45))}" +
                            "@keyframes floatY{0%,100%{transform:translateY(0)}50%{transform:translateY(-5px)}}" +
                            ".towerIcon.shoot{animation:towerRecoil .28s ease}" +
                            "@keyframes towerRecoil{0%{transform:translateY(0) scale(1)}40%{transform:translateY(2px) scale(1.08) rotate(-4deg)}100%{transform:translateY(0) scale(1)}}" +
                            ".towerIcon.rivalPush{animation:rivalRecoil .32s ease}" +
                            "@keyframes rivalRecoil{0%{transform:translateY(0)}45%{transform:translateY(3px) scale(1.06) rotate(4deg)}100%{transform:translateY(0)}}" +
                            ".towerIcon.player.hitPlayer{animation:hitPlayer .48s ease!important}" +
                            "@keyframes hitPlayer{0%,100%{transform:translate(0,0) rotate(0);filter:drop-shadow(0 6px 12px rgba(30,64,175,.4))}" +
                            "12%{transform:translate(-10px,4px) rotate(-6deg);filter:drop-shadow(0 0 18px #ef4444) brightness(1.15)}" +
                            "35%{transform:translate(8px,-3px) rotate(5deg);filter:drop-shadow(0 0 14px #f87171)}" +
                            "58%{transform:translate(-5px,2px) rotate(-3deg);filter:drop-shadow(0 0 10px #fca5a5)}" +
                            "80%{transform:translate(3px,0) rotate(2deg)}}" +
                            ".towerIcon.rival.hitRival{animation:hitRival .48s ease!important}" +
                            "@keyframes hitRival{0%,100%{transform:translate(0,0) rotate(0);filter:drop-shadow(0 6px 12px rgba(190,24,93,.45))}" +
                            "12%{transform:translate(10px,4px) rotate(6deg);filter:drop-shadow(0 0 18px #3b82f6) brightness(1.12)}" +
                            "35%{transform:translate(-7px,-3px) rotate(-4deg);filter:drop-shadow(0 0 14px #60a5fa)}" +
                            "58%{transform:translate(6px,2px) rotate(3deg);filter:drop-shadow(0 0 10px #93c5fd)}" +
                            "80%{transform:translate(-3px,0) rotate(-2deg)}}" +
                            ".muzzle{position:absolute;right:-4px;top:50%;width:0;height:0;opacity:0;border:8px solid transparent;border-left:14px solid #fbbf24;transform:translateY(-50%);pointer-events:none}" +
                            ".muzzle.on{opacity:1;animation:muzzlePop .22s ease forwards}" +
                            "@keyframes muzzlePop{0%{opacity:0;transform:translateY(-50%) scale(.3)}60%{opacity:1;transform:translateY(-50%) scale(1)}100%{opacity:0;transform:translate(-6px,-50%) scale(.6)}}" +
                            ".wrapIco{position:relative;display:inline-block;min-width:120px}" +
                            "@media(max-width:720px){.duel{grid-template-columns:1fr}}" +
                            "</style></head><body>" +
                            "<div class='card'><b>C\u00f3mo va el duelo:</b> T\u00fa defiendes tu base con <b>una torre</b> que mejoras con <b>Decorators</b>. Hay una <b>torre rival</b> que usa el mismo patr\u00f3n. Ambas compiten por el <b>cristal central</b>.<br/><span class='hint'>Las animaciones de las torres son solo visuales; la l\u00f3gica sigue en Java (patr\u00f3n Decorator).</span></div>" +
                            "<div id='quickState' class='card hint'>Estado: cargando...</div>" +
                            "<div id='relicCard' class='card'><b>Cristal central</b> (qui\u00e9n lo domina)<div class='relicLabels'><span>Torre rival</span><span>Tu torre</span></div><div class='relicBar'><div id='relicFill' class='relicFill'></div></div><div class='hint' style='margin-top:6px'>Control: <span id='relicPct'>50</span>/100 \u2014 arriba = mejor para ti</div></div>" +
                            "<div id='statsRow' class='card grid'>" +
                            "<div id='goldCard' class='stat'><b>Oro</b><div id='gold' class='big'>-</div></div>" +
                            "<div id='hpCard' class='stat'><b>Tu base (PV)</b><div id='hp' class='big'>-</div></div>" +
                            "<div id='rivalHpCard' class='stat'><b>Base rival (PV)</b><div id='rivalHp' class='big'>-</div></div>" +
                            "<div id='waveCard' class='stat'><b>Oleada</b><div id='wave' class='big'>-</div></div>" +
                            "<div id='enemyCard' class='stat'><b>Enemigos</b><div id='enemyCount' class='big'>-</div></div>" +
                            "</div>" +
                            "<div class='card duel'>" +
                            "<div class='towerPanel' style='border-left:4px solid #2563eb;padding-left:10px'>" +
                            "<div class='wrapIco'><div id='playerTowerIcon' class='towerIcon player' title='Tu torre'>" +
                            "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 120' width='120' height='144' aria-hidden='true'>" +
                            "<defs><linearGradient id='gradPlayer' x1='0' y1='0' x2='0' y2='1'><stop offset='0' stop-color='#93c5fd'/><stop offset='.5' stop-color='#3b82f6'/><stop offset='1' stop-color='#1d4ed8'/></linearGradient></defs>" +
                            "<ellipse cx='50' cy='112' rx='38' ry='8' fill='rgba(30,64,175,.25)'/>" +
                            "<rect x='32' y='82' width='36' height='32' fill='#1e3a8a' rx='4'/>" +
                            "<rect x='24' y='48' width='52' height='40' fill='url(#gradPlayer)' rx='5'/>" +
                            "<rect x='18' y='26' width='64' height='28' fill='#60a5fa' rx='4'/>" +
                            "<rect x='12' y='12' width='76' height='18' fill='#bfdbfe' rx='3'/>" +
                            "<rect x='18' y='4' width='14' height='12' fill='#e0f2fe'/><rect x='43' y='4' width='14' height='12' fill='#e0f2fe'/><rect x='68' y='4' width='14' height='12' fill='#e0f2fe'/>" +
                            "<circle cx='50' cy='62' r='8' fill='#fef9c3' stroke='#ca8a04' stroke-width='2'/><circle cx='53' cy='59' r='3' fill='#fff' opacity='.9'/>" +
                            "</svg></div><span id='playerMuzzle' class='muzzle'></span></div>" +
                            "<div><b>Tu torre</b><br/><span id='towerName'></span><br/>Da\u00f1o <span id='dmg'></span> | Cadencia <span id='rate'></span> | Alcance <span id='range'></span><br/><span class='hint'>Mejoras: <span id='upgrades'></span></span></div></div>" +
                            "<div class='towerPanel' style='border-left:4px solid #db2777;padding-left:10px'>" +
                            "<div class='wrapIco'><div id='rivalTowerIcon' class='towerIcon rival' title='Torre rival'>" +
                            "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 120' width='120' height='144' aria-hidden='true'>" +
                            "<defs><linearGradient id='gradRival' x1='0' y1='0' x2='0' y2='1'><stop offset='0' stop-color='#f9a8d4'/><stop offset='.5' stop-color='#db2777'/><stop offset='1' stop-color='#9d174d'/></linearGradient></defs>" +
                            "<ellipse cx='50' cy='112' rx='38' ry='8' fill='rgba(157,23,77,.28)'/>" +
                            "<rect x='32' y='82' width='36' height='32' fill='#831843' rx='4'/>" +
                            "<rect x='24' y='48' width='52' height='40' fill='url(#gradRival)' rx='5'/>" +
                            "<rect x='18' y='26' width='64' height='28' fill='#ec4899' rx='4'/>" +
                            "<rect x='12' y='12' width='76' height='18' fill='#fbcfe8' rx='3'/>" +
                            "<rect x='18' y='4' width='14' height='12' fill='#fce7f3'/><rect x='43' y='4' width='14' height='12' fill='#fce7f3'/><rect x='68' y='4' width='14' height='12' fill='#fce7f3'/>" +
                            "<circle cx='50' cy='62' r='8' fill='#fda4af' stroke='#9f1239' stroke-width='2'/><circle cx='53' cy='59' r='3' fill='#fff' opacity='.85'/>" +
                            "</svg></div><span id='rivalMuzzle' class='muzzle' style='left:-4px;right:auto;border-left:none;border-right:14px solid #f472b6;transform:translateY(-50%)'></span></div>" +
                            "<div><b>Torre rival</b> (CPU)<br/><span id='rivalTowerName'></span><br/>Da\u00f1o <span id='rivalDmg'></span> | Cadencia <span id='rivalRate'></span> | Alcance <span id='rivalRange'></span><br/><span class='hint'>Mejoras: <span id='rivalUpgrades'></span></span></div></div>" +
                            "</div>" +
                            "<div class='card'>" +
                            "<button id='startBtn' class='primary' onclick=\"sendAction('startWave')\">Iniciar oleada</button>" +
                            "<button id='rapidBtn' onclick=\"sendAction('upgrade:rapid')\">Disparo r\u00e1pido (30)</button>" +
                            "<button id='freezeBtn' onclick=\"sendAction('upgrade:freeze')\">Congelaci\u00f3n (35)</button>" +
                            "<button id='shieldBtn' onclick=\"sendAction('upgrade:shield')\">Rompe escudos (25)</button>" +
                            "<button id='goldBtn' onclick=\"sendAction('upgrade:gold')\">Generador de oro (40)</button>" +
                            "<button class='danger' onclick=\"sendAction('reset')\">Reiniciar</button>" +
                            "<div id='guide' class='hint' style='margin-top:8px'>Pulsa <b>Iniciar oleada</b> para empezar.</div>" +
                            "</div>" +
                            "<div class='card'><h3>Registro de eventos</h3><pre id='log'></pre></div>" +
                            "<script>" +
                            "let prevHp=null;let prevRivalHp=null;let prevUp='';let prevRelic=null;let prevEnemyCount=null;" +
                            "function triggerAnim(el,cls,ms){ms=ms||320;el.classList.remove(cls);void el.offsetWidth;el.classList.add(cls);setTimeout(()=>el.classList.remove(cls),ms);}" +
                            "function flashMuzzle(id){const m=document.getElementById(id);if(!m)return;m.classList.remove('on');void m.offsetWidth;m.classList.add('on');setTimeout(()=>m.classList.remove('on'),240);}" +
                            "function setStatLevel(id,level){const el=document.getElementById(id);el.className='stat '+level;}" +
                            "function setGuide(text){document.getElementById('guide').textContent=text;}" +
                            "function parseLastLogLine(log){const lines=(log||'').trim().split('\\n');return lines.length?lines[lines.length-1]:'';}" +
                            "function updateButtons(s){const over=s.matchOutcome!==0;document.getElementById('rapidBtn').disabled=over||s.gold<30;document.getElementById('freezeBtn').disabled=over||s.gold<35;document.getElementById('shieldBtn').disabled=over||s.gold<25;document.getElementById('goldBtn').disabled=over||s.gold<40;document.getElementById('startBtn').disabled=over||s.waveRunning;}" +
                            "function updateStateMessage(s){let badge='status-ok';let txt='Estado estable';let extra='';" +
                            "if(s.matchOutcome===1){badge='status-ok';txt='\u00a1Victoria! Base rival destruida';extra='';}" +
                            "else if(s.matchOutcome===2){badge='status-danger';txt='Derrota: tu base cay\u00f3';extra='';}" +
                            "else{const hp=s.baseHealth;const enemies=s.enemies.length;if(hp<=25){badge='status-danger';txt='Base en peligro';}else if(hp<=55||enemies>=8){badge='status-warn';txt='Atenci\u00f3n: presi\u00f3n enemiga';}extra=s.waveRunning?' | Oleada activa':' | Oleada detenida';}" +
                            "document.getElementById('quickState').innerHTML='Estado: <span class=\"status '+badge+'\">'+txt+'</span>'+extra;}" +
                            "async function sendAction(action){await fetch('/api/action',{method:'POST',headers:{'Content-Type':'text/plain'},body:action});await refresh();}" +
                            "async function refresh(){const r=await fetch('/api/state');const s=await r.json();" +
                            "document.getElementById('gold').textContent=s.gold;" +
                            "document.getElementById('hp').textContent=s.baseHealth;" +
                            "document.getElementById('rivalHp').textContent=s.rivalBaseHealth;" +
                            "document.getElementById('wave').textContent=s.wave + (s.waveRunning?' (en curso)':'');" +
                            "document.getElementById('enemyCount').textContent=s.enemies.length;" +
                            "document.getElementById('towerName').textContent=s.towerName;" +
                            "document.getElementById('dmg').textContent=s.towerDamage;" +
                            "document.getElementById('rate').textContent=s.towerFireRate;" +
                            "document.getElementById('range').textContent=s.towerRange;" +
                            "document.getElementById('upgrades').textContent=s.upgrades;" +
                            "document.getElementById('rivalTowerName').textContent=s.rivalTowerName;" +
                            "document.getElementById('rivalDmg').textContent=s.rivalTowerDamage;" +
                            "document.getElementById('rivalRate').textContent=s.rivalTowerFireRate;" +
                            "document.getElementById('rivalRange').textContent=s.rivalTowerRange;" +
                            "document.getElementById('rivalUpgrades').textContent=s.rivalUpgrades;" +
                            "document.getElementById('relicPct').textContent=s.relicControl;" +
                            "document.getElementById('relicFill').style.width=s.relicControl+'%';" +
                            "document.getElementById('log').textContent=s.log;" +
                            "setStatLevel('goldCard',s.gold>=40?'ok':(s.gold>=25?'warn':'dangerStat'));" +
                            "setStatLevel('enemyCard',s.enemies.length>=8?'dangerStat':(s.enemies.length>=4?'warn':'ok'));" +
                            "setStatLevel('waveCard',s.waveRunning?'warn':'ok');" +
                            "setStatLevel('hpCard',s.baseHealth<=25?'dangerStat':(s.baseHealth<=55?'warn':'ok'));" +
                            "setStatLevel('rivalHpCard',s.rivalBaseHealth<=25?'dangerStat':(s.rivalBaseHealth<=55?'warn':'ok'));" +
                            "if(prevHp!==null&&s.baseHealth<prevHp){document.getElementById('hpCard').classList.add('flash');setTimeout(()=>document.getElementById('hpCard').classList.remove('flash'),380);triggerAnim(document.getElementById('playerTowerIcon'),'hitPlayer',500);}" +
                            "if(prevRivalHp!==null&&s.rivalBaseHealth<prevRivalHp){document.getElementById('rivalHpCard').classList.add('flash');setTimeout(()=>document.getElementById('rivalHpCard').classList.remove('flash'),380);triggerAnim(document.getElementById('rivalTowerIcon'),'hitRival',500);}" +
                            "if(prevUp&&prevUp!==s.upgrades){document.getElementById('statsRow').classList.add('pulse');setTimeout(()=>document.getElementById('statsRow').classList.remove('pulse'),320);}" +
                            "if(prevRelic!==null&&Math.abs(prevRelic-s.relicControl)>=8){document.getElementById('relicCard').classList.add('pulse');setTimeout(()=>document.getElementById('relicCard').classList.remove('pulse'),320);}" +
                            "if(s.waveRunning&&s.matchOutcome===0&&prevEnemyCount!==null&&s.enemies.length<prevEnemyCount){triggerAnim(document.getElementById('playerTowerIcon'),'shoot',320);flashMuzzle('playerMuzzle');}" +
                            "if(s.waveRunning&&s.matchOutcome===0&&prevRelic!==null&&s.relicControl<prevRelic-1){triggerAnim(document.getElementById('rivalTowerIcon'),'rivalPush',320);flashMuzzle('rivalMuzzle');}" +
                            "prevHp=s.baseHealth;prevRivalHp=s.rivalBaseHealth;prevUp=s.upgrades;prevRelic=s.relicControl;prevEnemyCount=s.enemies.length;updateButtons(s);updateStateMessage(s);" +
                            "const last=parseLastLogLine(s.log);" +
                            "if(s.matchOutcome===1){setGuide('Ganaste. Pulsa Reiniciar para otra partida.');}" +
                            "else if(s.matchOutcome===2){setGuide('Perdiste. Pulsa Reiniciar e intenta otra vez.');}" +
                            "else if(!s.waveRunning&&s.wave===0){setGuide('Pulsa Iniciar oleada. T\u00fa y la rival competir\u00e1n por el cristal.');}" +
                            "else if(last.includes('No hay suficiente oro')){setGuide('Te falta oro para esa mejora. Sigue defendiendo.');}" +
                            "else if(s.relicControl<=32){setGuide('El cristal favorece al rival: te est\u00e1n da\u00f1ando la base. Mata enemigos para recuperarlo.');}" +
                            "else if(s.relicControl>=68){setGuide('Buen momento: el cristal te favorece y da\u00f1as la base rival.');}" +
                            "else if(s.baseHealth<=25){setGuide('\u00a1Urgente! Tu base en peligro.');}" +
                            "else if(s.enemies.length>=8){setGuide('Muchos enemigos: mejora alcance o cadencia.');}" +
                            "else if(s.waveRunning){setGuide('Oleada en curso: gana el cristal con bajas y aguanta.');}" +
                            "else{setGuide('Oleada pausada. Inicia otra o compra mejoras.');}}" +
                            "setInterval(refresh,1000);refresh();" +
                            "</script></body></html>";
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static class ActionHandler implements HttpHandler {
        private final TowerDefenseEngine engine;

        ActionHandler(TowerDefenseEngine engine) {
            this.engine = engine;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
            String result;
            if ("startWave".equalsIgnoreCase(body)) {
                result = engine.startWave();
            } else if (body.startsWith("upgrade:")) {
                result = engine.applyUpgrade(body.substring("upgrade:".length()));
            } else if ("reset".equalsIgnoreCase(body)) {
                engine.reset();
                result = "Juego reiniciado.";
            } else {
                result = "Acci\u00f3n desconocida.";
            }

            sendJson(exchange, "{\"status\":\"" + escapeJson(result) + "\"}");
        }
    }

    private static void sendJson(HttpExchange exchange, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeJson(String text) {
        return text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}
