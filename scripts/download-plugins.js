// 서버 플러그인 자동 다운로드 스크립트
// 실행: node scripts/download-plugins.js
const https = require('https');
const http  = require('http');
const fs    = require('fs');
const path  = require('path');

const pluginsDir = path.join(__dirname, '..', 'server', 'plugins');
if (!fs.existsSync(pluginsDir)) fs.mkdirSync(pluginsDir, { recursive: true });

// ─── 자동 다운로드 가능한 플러그인 ────────────────────────────
const AUTO_PLUGINS = [
    {
        name: 'LuckPerms',
        file: 'LuckPerms-Bukkit-5.5.54.jar',
        url:  'https://download.luckperms.net/1642/bukkit/loader/LuckPerms-Bukkit-5.5.54.jar',
        desc: '권한 관리 - 관리자/일반 플레이어 구분',
    },
    {
        name: 'EssentialsX',
        file: 'EssentialsX-2.21.2.jar',
        url:  'https://github.com/EssentialsX/Essentials/releases/download/2.21.2/EssentialsX-2.21.2.jar',
        desc: '/spawn /home /tpa 등 기본 명령어',
    },
    {
        name: 'ProtocolLib',
        file: 'ProtocolLib.jar',
        url:  'https://github.com/dmulloy2/ProtocolLib/releases/download/5.4.0/ProtocolLib.jar',
        desc: '다른 플러그인들의 필수 의존성',
    },
    {
        name: 'Vault',
        file: 'Vault-1.7.3.jar',
        url:  'https://github.com/MilkBowl/Vault/releases/download/1.7.3/Vault.jar',
        desc: '경제 시스템 API',
    },
    {
        name: 'PlaceholderAPI',
        file: 'PlaceholderAPI-2.12.2.jar',
        url:  'https://github.com/PlaceholderAPI/PlaceholderAPI/releases/download/2.12.2/PlaceholderAPI-2.12.2.jar',
        desc: '플레이어 변수 시스템 (%player_name% 등)',
    },
    {
        name: 'DecentHolograms',
        file: 'DecentHolograms-2.10.0.jar',
        url:  'https://github.com/DecentSoftware-eu/DecentHolograms/releases/download/2.10.0/DecentHolograms-2.10.0.jar',
        desc: '던전 입구, 랭킹 등 플로팅 텍스트',
    },
    {
        name: 'TAB',
        file: 'TAB-6.0.2.jar',
        url:  'https://github.com/NEZNAMY/TAB/releases/download/6.0.2/TAB.v6.0.2.-.Vanilla.jar',
        desc: '탭리스트에 직업/레벨 표시, 네임태그 꾸미기',
    },
];

// ─── 수동 설치 안내 플러그인 ──────────────────────────────────
const MANUAL_PLUGINS = [
    {
        name: 'MythicMobs (Free)',
        url:  'https://www.spigotmc.org/resources/mythicmobs.5702/',
        desc: '커스텀 보스/몬스터 생성 - 회원가입 후 무료 다운로드',
    },
    {
        name: 'Citizens',
        url:  'https://www.spigotmc.org/resources/citizens.13811/',
        desc: '퀘스트 NPC, 상점 NPC 생성 - 회원가입 후 무료 다운로드',
    },
    {
        name: 'WorldEdit',
        url:  'https://dev.bukkit.org/projects/worldedit/files',
        desc: '던전/마을 건축 툴',
    },
    {
        name: 'WorldGuard',
        url:  'https://dev.bukkit.org/projects/worldguard/files',
        desc: 'PvP 구역, 안전 마을 등 지역 보호',
    },
    {
        name: 'ChestShop',
        url:  'https://www.spigotmc.org/resources/chestshop.51731/',
        desc: '플레이어 상점 시스템',
    },
    {
        name: 'Multiverse-Core',
        url:  'https://www.spigotmc.org/resources/multiverse-core.390/',
        desc: '던전 전용 멀티월드',
    },
];

// ─── 다운로드 함수 ─────────────────────────────────────────────

function downloadFile(url, dest) {
    return new Promise((resolve, reject) => {
        const file = fs.createWriteStream(dest);
        const doReq = (u) => {
            const prot = u.startsWith('https') ? https : http;
            prot.get(u, (res) => {
                if ([301, 302, 307, 308].includes(res.statusCode)) {
                    file.close(); fs.unlink(dest, () => {});
                    downloadFile(res.headers.location, dest).then(resolve).catch(reject);
                    return;
                }
                if (res.statusCode !== 200) {
                    file.close(); fs.unlink(dest, () => {});
                    reject(new Error(`HTTP ${res.statusCode}`)); return;
                }
                let size = 0;
                res.on('data', chunk => { size += chunk.length; });
                res.pipe(file);
                file.on('finish', () => { file.close(); resolve(size); });
            }).on('error', err => { file.close(); fs.unlink(dest, () => {}); reject(err); });
        };
        doReq(url);
    });
}

// ─── 메인 실행 ────────────────────────────────────────────────

const GREEN  = '\x1b[32m';
const YELLOW = '\x1b[33m';
const RED    = '\x1b[31m';
const CYAN   = '\x1b[36m';
const RESET  = '\x1b[0m';
const BOLD   = '\x1b[1m';

async function main() {
    console.log('\n' + BOLD + CYAN + '════════════════════════════════════════' + RESET);
    console.log(BOLD + CYAN + '  RPG 서버 플러그인 자동 설치' + RESET);
    console.log(BOLD + CYAN + '════════════════════════════════════════' + RESET + '\n');

    let success = 0, skip = 0, fail = 0;

    for (const plugin of AUTO_PLUGINS) {
        const dest = path.join(pluginsDir, plugin.file);

        if (fs.existsSync(dest)) {
            console.log(`${GREEN}  ✓ 이미 설치됨${RESET}  ${plugin.name}`);
            skip++;
            continue;
        }

        process.stdout.write(`  ⬇ ${plugin.name} 다운로드 중...`);
        try {
            const bytes = await downloadFile(plugin.url, dest);
            const mb = (bytes / 1024 / 1024).toFixed(1);
            console.log(`\r${GREEN}  ✓ 완료${RESET}  ${plugin.name} ${YELLOW}(${mb} MB)${RESET}`);
            success++;
        } catch (e) {
            console.log(`\r${RED}  ✗ 실패${RESET}  ${plugin.name}: ${e.message}`);
            fail++;
        }
    }

    console.log('\n' + BOLD + '─── 수동 설치 필요 ───────────────────────' + RESET);
    console.log(YELLOW + '  아래 플러그인은 사이트 회원가입 후 직접 다운로드해야 합니다:' + RESET);
    for (const p of MANUAL_PLUGINS) {
        console.log(`\n  ${BOLD}${p.name}${RESET}`);
        console.log(`  ${p.desc}`);
        console.log(`  ${CYAN}${p.url}${RESET}`);
    }

    console.log('\n' + BOLD + CYAN + '════════════════════════════════════════' + RESET);
    console.log(`  ${GREEN}완료: ${success}개${RESET}  ${YELLOW}건너뜀: ${skip}개${RESET}  ${RED}실패: ${fail}개${RESET}`);
    console.log(`  설치 경로: ${pluginsDir}`);
    console.log(BOLD + CYAN + '════════════════════════════════════════' + RESET + '\n');
}

main();
