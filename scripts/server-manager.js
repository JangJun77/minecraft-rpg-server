// 서버 관리 스크립트 - 서버 시작/정지/상태 확인
const { spawn, execSync } = require('child_process');
const path = require('path');
const fs = require('fs');

const serverDir = path.join(__dirname, '..', 'server');
const PAPER_VERSION = '26.1.2';
const PAPER_BUILD = '66';
const PAPER_JAR = `paper-${PAPER_VERSION}-${PAPER_BUILD}.jar`;

const log = {
  info: (msg) => console.log(`\x1b[36m[서버]\x1b[0m ${msg}`),
  success: (msg) => console.log(`\x1b[32m[서버]\x1b[0m ${msg}`),
  error: (msg) => console.log(`\x1b[31m[서버]\x1b[0m ${msg}`),
};

let serverProcess = null;

function startServer() {
  const jarPath = path.join(serverDir, PAPER_JAR);
  if (!fs.existsSync(jarPath)) {
    log.error(`서버 JAR을 찾을 수 없습니다: ${jarPath}`);
    log.info('npm run setup 을 먼저 실행하세요.');
    process.exit(1);
  }

  log.info('RPG 서버를 시작합니다...');

  const jvmArgs = [
    '-Xmx4G', '-Xms2G',
    '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled',
    '-XX:MaxGCPauseMillis=200', '-XX:+UnlockExperimentalVMOptions',
    '-XX:+DisableExplicitGC', '-XX:+AlwaysPreTouch',
    '-jar', PAPER_JAR, '--nogui'
  ];

  serverProcess = spawn('java', jvmArgs, {
    cwd: serverDir,
    stdio: ['inherit', 'inherit', 'inherit']
  });

  serverProcess.on('spawn', () => {
    log.success('서버 프로세스 시작됨 (PID: ' + serverProcess.pid + ')');
    log.info('접속 주소: localhost:25565');
    log.info('서버를 중지하려면 서버 콘솔에서 "stop" 을 입력하세요.');
  });

  serverProcess.on('close', (code) => {
    log.info(`서버 종료됨 (종료 코드: ${code})`);
    serverProcess = null;
  });

  serverProcess.on('error', (err) => {
    log.error(`서버 실행 오류: ${err.message}`);
    log.info('Java 17+ 가 설치되어 있는지 확인하세요.');
  });

  // SIGINT (Ctrl+C) 처리
  process.on('SIGINT', () => {
    if (serverProcess) {
      log.info('서버 종료 신호 전송 중...');
      serverProcess.kill('SIGTERM');
    }
    process.exit(0);
  });
}

function buildPlugin() {
  log.info('플러그인 빌드 중...');
  try {
    execSync('mvn clean package -f pom.xml', {
      cwd: path.join(__dirname, '..'),
      stdio: 'inherit'
    });

    // 빌드된 JAR을 plugins 폴더로 복사
    const targetJar = path.join(__dirname, '..', 'target', 'RPGServer-1.0.0.jar');
    const pluginsDir = path.join(serverDir, 'plugins');
    const destJar = path.join(pluginsDir, 'RPGServer-1.0.0.jar');

    if (fs.existsSync(targetJar)) {
      if (!fs.existsSync(pluginsDir)) fs.mkdirSync(pluginsDir, { recursive: true });
      fs.copyFileSync(targetJar, destJar);
      log.success('플러그인 빌드 완료 및 복사됨: ' + destJar);
    }
  } catch (err) {
    log.error('빌드 실패: ' + err.message);
    process.exit(1);
  }
}

// 커맨드라인 인수 처리
const command = process.argv[2];
switch (command) {
  case 'start':
    startServer();
    break;
  case 'build':
    buildPlugin();
    break;
  default:
    console.log('사용법: node server-manager.js <start|build>');
    break;
}
