package dev.rdf453.ApothicAutoEnchant.util;

import net.minecraft.world.entity.player.Player;

/*
 * 설계 메모 (2026-07-22 기준)
 * - 현재 상태:
 *   1) 레벨 구간별 누적 XP 계산식과 목표 레벨까지 필요한 포인트 계산 함수가 구현되어 있다.
 * - 다음 작업:
 *   1) TableBlockEntity 주입/회수 시나리오에 맞춘 래퍼 함수를 분리해 호출부 부호 실수를 줄인다.
 *   2) 경계값(0레벨, 고레벨, 부분 경험치 바) 테스트 케이스를 추가한다.
 * - 리스크/주의:
 *   1) getXpNeedPoint는 targetLevel <= currentLevel일 때 0을 반환하므로 감소/회수 계산과 분리해 써야 한다.
 */
public class XpTransfer {
    
    private XpTransfer() {}

    public static int getTotalExperience(Player player) {
        int level = Math.max(0, player.experienceLevel);
        int xpForNextLevel = getXpForLevel(level + 1) - getXpForLevel(level);
        int barXp = (int) (player.experienceProgress * xpForNextLevel);
        return getXpForLevel(level) + barXp;
    }

    public static int getXpForLevelWithProgress(Player player, int targetLevel) {
        int level = Math.max(0, targetLevel);
        int xpForNextLevel = getXpForLevel(level + 1) - getXpForLevel(level);
        int barXp = (int) (player.experienceProgress * xpForNextLevel);
        return getXpForLevel(level) + barXp;
    }

    public static int getXpForLevel(int level) {
        if (level <= 0) return 0;
        if (level <= 16) return level * level + 6 * level;
        if (level <= 31) return (int) (2.5 * level * level - 40.5 * level + 360);
        return (int) (4.5 * level * level - 162.5 * level + 2220);
    }

    
    public static int getXpNeedPoint(Player player, int targetLevel) {
        return Math.max(0, getXpForLevel(targetLevel) - getTotalExperience(player));
    }

    public static int getLevelForExperience(long xp) {
    if (xp < 353) 
        return (int) (Math.sqrt((double) xp + 9) - 3);
    
    else if (xp < 1508) 
        return (int) (Math.sqrt((double) xp * 0.4 - 78.390625) + 8.125);

    else 
        return (int) ((162.5 + Math.sqrt(18.0 * xp - 13553.75)) / 9.0);
    
}

}



    
