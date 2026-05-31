// 서버 초기 설정 스크립트
const https = require('https');
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');

const serverDir = path.join(__dirname, '..', 'server');
const PAPER_VERSION = '26.1.2';
const PAPER_BUILD = '66';
const PAPER_JAR = `paper-${PAPER_VERSION}-${PAPER_BUILD}.jar`;
const PAPER_URL = `https://api.papermc.io/v2/projects/paper/versions/${PAPER_VERSION}/builds/${PAPER_BUILD}/downloads/${PAPER_JAR}`;

// 색상 출력 헬퍼
const log = {
  info: (msg) => console.log(`\x1b[36m[정보]\x1b[0m ${msg}`),
  success: (msg) => console.log(`\x1b[32m[완료]\x1b[0m ${msg}`),
  warn: (msg) => console.log(`\x1b[33m[경고]\x1b[0m ${msg}`),
  error: (msg) => console.log(`\x1b[31m[오류]\x1b[0m ${msg}`),
};

async function setup() {
  console.log('\n========================================');
  console.log('  친구들의 RPG 서버 - 초기 설정');
  console.log('========================================\n');

  // 1. server 디렉토리 생성
  if (!fs.existsSync(serverDir)) {
    fs.mkdirSync(serverDir, { recursive: true });
    log.success('server 디렉토리 생성 완료');
  }

  // 2. eula.txt 생성 (Minecraft EULA 동의)
  const eulaPath = path.join(serverDir, 'eula.txt');
  if (!fs.existsSync(eulaPath)) {
    fs.writeFileSync(eulaPath, '#Minecraft EULA\neula=true\n');
    log.success('eula.txt 생성 완료');
  }

  // 3. server.properties 생성
  const propsPath = path.join(serverDir, 'server.properties');
  if (!fs.existsSync(propsPath)) {
    const props = `#Minecraft server properties
server-port=25565
max-players=10
motd=\\u00a76\\u00a7l친구들의 RPG 서버 \\u00a7r\\u00a7e| 모험이 기다립니다!
difficulty=normal
gamemode=survival
spawn-protection=0
online-mode=true
white-list=false
pvp=true
level-name=world
view-distance=10
simulation-distance=10
`;
    fs.writeFileSync(propsPath, props);
    log.success('server.properties 생성 완료');
  }

  // 4. plugins 디렉토리 생성
  const pluginsDir = path.join(serverDir, 'plugins');
  if (!fs.existsSync(pluginsDir)) {
    fs.mkdirSync(pluginsDir, { recursive: true });
    log.success('plugins 디렉토리 생성 완료');
  }

  // 5. start.bat 생성 (Windows용 서버 시작 스크립트)
  const startBat = path.join(serverDir, 'start.bat');
  fs.writeFileSync(startBat, `@echo off
title RPG Minecraft Server
java -Xmx4G -Xms2G -XX:+UseG1GC -XX:+ParallelRefProcEnabled ^
  -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions ^
  -XX:+DisableExplicitGC -XX:+AlwaysPreTouch ^
  -XX:G1NewSizePercent=30 -XX:G1MaxNewSizePercent=40 ^
  -XX:G1HeapRegionSize=8M -XX:G1ReservePercent=20 ^
  -XX:G1HeapWastePercent=5 -XX:G1MixedGCCountTarget=4 ^
  -XX:InitiatingHeapOccupancyPercent=15 ^
  -XX:G1MixedGCLiveThresholdPercent=90 ^
  -XX:G1RSetUpdatingPauseTimePercent=5 ^
  -XX:SurvivorRatio=32 -XX:+PerfDisableSharedMem ^
  -XX:MaxTenuringThreshold=1 ^
  -jar ${PAPER_JAR} --nogui
pause
`);
  log.success('start.bat 생성 완료 (4GB RAM 최적화 설정)');

  // 6. start.sh 생성 (Linux/Mac용)
  const startSh = path.join(serverDir, 'start.sh');
  fs.writeFileSync(startSh, `#!/bin/bash
java -Xmx4G -Xms2G -XX:+UseG1GC -XX:+ParallelRefProcEnabled \\
  -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions \\
  -XX:+DisableExplicitGC -XX:+AlwaysPreTouch \\
  -jar ${PAPER_JAR} --nogui
`);
  log.success('start.sh 생성 완료');

  // 7. Paper 서버 다운로드 안내
  const paperJarPath = path.join(serverDir, PAPER_JAR);
  if (!fs.existsSync(paperJarPath)) {
    log.warn(`Paper 서버 JAR이 없습니다.`);
    log.info(`다음 URL에서 수동으로 다운로드하세요:`);
    log.info(`https://papermc.io/downloads/paper`);
    log.info(`다운로드 후 server/${PAPER_JAR} 로 저장하세요.`);
  }

  // 8. 플러그인 빌드 안내
  log.info('\n다음 단계:');
  log.info('1. Java 17+ 설치 확인');
  log.info('2. Maven 설치: https://maven.apache.org/download.cgi');
  log.info('3. npm run build  →  플러그인 빌드');
  log.info('4. target/RPGServer-1.0.0.jar  →  server/plugins/ 폴더에 복사');
  log.info(`5. server/${PAPER_JAR}  →  Paper 서버 JAR 배치`);
  log.info('6. server/start.bat 실행으로 서버 시작!');

  console.log('\n========================================');
  log.success('초기 설정 완료!');
  console.log('========================================\n');
}

setup().catch(log.error);
