// 서버 환경 헬스체크 (npm test)
const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const log = {
  ok: (msg) => console.log(`\x1b[32m  ✓\x1b[0m ${msg}`),
  fail: (msg) => console.log(`\x1b[31m  ✗\x1b[0m ${msg}`),
  info: (msg) => console.log(`\x1b[33m  !\x1b[0m ${msg}`),
};

let allPassed = true;

function check(name, fn) {
  try {
    const result = fn();
    if (result === false) {
      log.fail(name);
      allPassed = false;
    } else {
      log.ok(name + (typeof result === 'string' ? ` (${result})` : ''));
    }
  } catch {
    log.fail(name);
    allPassed = false;
  }
}

console.log('\n========================================');
console.log('  RPG 서버 환경 체크');
console.log('========================================\n');

// Java 버전 확인
check('Java 설치 확인', () => {
  const output = execSync('java -version 2>&1').toString();
  const match = output.match(/version "(\d+)/);
  if (!match) return false;
  const ver = parseInt(match[1]);
  if (ver < 17) { allPassed = false; return `Java ${ver} (17 이상 필요!)`; }
  return `Java ${ver}`;
});

// Maven 확인
check('Maven 설치 확인', () => {
  const output = execSync('mvn -version 2>&1').toString();
  return output.includes('Apache Maven') ? 'OK' : false;
});

// 소스 파일 확인
const srcFiles = [
  'src/main/java/com/rpgserver/RPGPlugin.java',
  'src/main/java/com/rpgserver/models/RPGPlayer.java',
  'src/main/java/com/rpgserver/models/PlayerClass.java',
  'src/main/java/com/rpgserver/managers/PlayerDataManager.java',
  'src/main/java/com/rpgserver/managers/SkillManager.java',
  'src/main/java/com/rpgserver/managers/QuestManager.java',
  'src/main/java/com/rpgserver/managers/PartyManager.java',
  'src/main/resources/plugin.yml',
  'src/main/resources/config.yml',
  'pom.xml',
];

const root = path.join(__dirname, '..');
srcFiles.forEach(file => {
  check(`소스 파일: ${file}`, () => fs.existsSync(path.join(root, file)));
});

// server 디렉토리 확인
check('server 디렉토리', () =>
  fs.existsSync(path.join(root, 'server')) ? 'OK' : false
);

// Paper JAR 확인
const paperJar = path.join(root, 'server', 'paper-26.1.2-66.jar');
if (!fs.existsSync(paperJar)) {
  log.info('Paper 서버 JAR 없음 → https://papermc.io/downloads/paper 에서 다운로드 필요');
}

console.log('\n========================================');
if (allPassed) {
  console.log('\x1b[32m  모든 체크 통과! 빌드 준비 완료.\x1b[0m');
  console.log('  npm run build 로 플러그인을 빌드하세요.');
} else {
  console.log('\x1b[31m  일부 체크 실패. 위 항목을 확인하세요.\x1b[0m');
  process.exit(1);
}
console.log('========================================\n');
