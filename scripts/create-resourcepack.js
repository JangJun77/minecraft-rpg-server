// RPG 서버 리소스팩 생성 스크립트 (3D 무기 모델 + 배고픔 UI 숨김)
// 실행: node scripts/create-resourcepack.js
const fs   = require('fs');
const path = require('path');
const zlib = require('zlib');

const outputZip = path.join(__dirname, '..', 'server', 'rpg-pack.zip');

// ─── 등급별 색상 팔레트 [main, light, dark, handle] ───────────
const PALETTES = {
    normal:    { main:[190,190,195], light:[225,225,230], dark:[130,130,135], handle:[139,90,43]  },
    uncommon:  { main:[70, 200,70 ], light:[130,240,130], dark:[40, 130,40 ], handle:[80, 55,25 ] },
    rare:      { main:[70, 130,220], light:[130,185,250], dark:[40, 80, 170], handle:[50, 50,120] },
    epic:      { main:[180,70, 230], light:[215,130,255], dark:[120,40, 170], handle:[80, 35,100] },
    legendary: { main:[235,180,45 ], light:[255,225,110], dark:[175,125,20 ], handle:[140,90, 20 ] },
};

const WEAPONS = [
    // [id, rarity, type]
    ['warrior_1','normal',   'sword'],
    ['warrior_2','uncommon', 'sword'],
    ['warrior_3','rare',     'sword'],
    ['warrior_4','epic',     'sword'],
    ['warrior_5','legendary','sword'],
    ['mage_1',   'normal',   'staff'],
    ['mage_2',   'uncommon', 'staff'],
    ['mage_3',   'rare',     'staff'],
    ['mage_4',   'epic',     'staff'],
    ['mage_5',   'legendary','staff'],
    ['archer_1', 'normal',   'bow'  ],
    ['archer_2', 'uncommon', 'bow'  ],
    ['archer_3', 'rare',     'bow'  ],
    ['archer_4', 'epic',     'crossbow'],
    ['archer_5', 'legendary','crossbow'],
    ['healer_1', 'normal',   'holy' ],
    ['healer_2', 'uncommon', 'holy' ],
    ['healer_3', 'rare',     'holy' ],
    ['healer_4', 'epic',     'holy' ],
    ['healer_5', 'legendary','holy' ],
];

// 무기 타입 → 베이스 아이템
const BASE_ITEMS = {
    sword:    ['wooden_sword', 'iron_sword', 'iron_sword', 'diamond_sword', 'netherite_sword'],
    staff:    ['blaze_rod', 'blaze_rod', 'end_rod', 'end_rod', 'blaze_rod'],
    bow:      ['bow', 'bow', 'bow', null, null],
    crossbow: [null, null, null, 'crossbow', 'crossbow'],
    holy:     ['wooden_hoe', 'golden_hoe', 'golden_hoe', 'diamond_hoe', 'netherite_hoe'],
};

// 무기 타입 → CMD 시작값
const CMD_BASE = { warrior: 10001, mage: 10011, archer: 10021, healer: 10031 };

// ─── PNG 생성 ─────────────────────────────────────────────────

function crc32(buf) {
    let c = 0xFFFFFFFF;
    for (let i = 0; i < buf.length; i++) {
        c ^= buf[i];
        for (let j = 0; j < 8; j++) c = (c>>>1)^(c&1 ? 0xEDB88320 : 0);
    }
    return (~c)>>>0;
}

function pngChunk(type, data) {
    const td = Buffer.concat([Buffer.from(type,'ascii'), data]);
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length,0);
    const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td),0);
    return Buffer.concat([len, td, crc]);
}

// 16x16 투명 PNG
function transparentPng() {
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(1,0); ihdr.writeUInt32BE(1,4);
    ihdr[8]=8; ihdr[9]=6;
    const raw = Buffer.from([0, 0,0,0,0]);
    return Buffer.concat([
        Buffer.from([0x89,0x50,0x4E,0x47,0x0D,0x0A,0x1A,0x0A]),
        pngChunk('IHDR', ihdr),
        pngChunk('IDAT', zlib.deflateSync(raw)),
        pngChunk('IEND', Buffer.alloc(0)),
    ]);
}

// 16x16 무기 텍스처 PNG 생성 (블레이드 + 핸들 색상)
function weaponTexturePng(palette) {
    const W = 16, H = 16;
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(W,0); ihdr.writeUInt32BE(H,4); ihdr[8]=8; ihdr[9]=6;

    const [mr,mg,mb] = palette.main;
    const [lr,lg,lb] = palette.light;
    const [dr,dg,db] = palette.dark;
    const [hr,hg,hb] = palette.handle;

    const rows = [];
    for (let y = 0; y < H; y++) {
        rows.push(0); // filter = None
        for (let x = 0; x < W; x++) {
            let r,g,b,a=255;
            if (y < 11) {
                // 블레이드 영역
                if      (x === 0)  { r=dr; g=dg; b=db; }       // 왼쪽 그림자
                else if (x === 1)  { r=mr; g=mg; b=mb; }       // 메인
                else if (x < 14)   { r=mr; g=mg; b=mb; }       // 메인
                else if (x === 14) { r=lr; g=lg; b=lb; }       // 하이라이트
                else               { r=lr; g=lg; b=lb; a=180;} // 엣지
            } else if (y === 11) {
                // 가드(크로스피스) 영역
                r=dr; g=dg; b=db;
            } else {
                // 핸들 영역
                if (x < 1 || x > 14) { r=0;  g=0;  b=0;  a=0; }   // 투명
                else if (x===1||x===14){ r=hr>>1; g=hg>>1; b=hb>>1; }
                else                  { r=hr; g=hg; b=hb; }
            }
            rows.push(r,g,b,a);
        }
    }
    return Buffer.concat([
        Buffer.from([0x89,0x50,0x4E,0x47,0x0D,0x0A,0x1A,0x0A]),
        pngChunk('IHDR', ihdr),
        pngChunk('IDAT', zlib.deflateSync(Buffer.from(rows))),
        pngChunk('IEND', Buffer.alloc(0)),
    ]);
}

// ─── 3D 모델 JSON ─────────────────────────────────────────────

const DISPLAY = {
    thirdperson_righthand: { rotation:[0,90,-35],  translation:[0,1.25,-3.5], scale:[0.85,0.85,0.85] },
    thirdperson_lefthand:  { rotation:[0,90,-35],  translation:[0,1.25,-3.5], scale:[0.85,0.85,0.85] },
    firstperson_righthand: { rotation:[0,-90,25],  translation:[1.13,3.2,1.13] },
    firstperson_lefthand:  { rotation:[0,90,-25],  translation:[1.13,3.2,1.13] },
    ground:  { translation:[0,3,0], scale:[0.5,0.5,0.5] },
    gui:     { rotation:[30,225,0], scale:[0.625,0.625,0.625] },
    fixed:   { rotation:[0,90,0],   scale:[0.5,0.5,0.5] },
};

function face(uv, tex='#0') { return { uv, texture:tex, cullface:undefined }; }
function allFaces(uv, tex='#0') {
    return { north:face(uv,tex), south:face(uv,tex), east:face(uv,tex), west:face(uv,tex), up:face(uv,tex), down:face(uv,tex) };
}

// ─ 전사: 검 3D 모델
function swordModel(texId) {
    return {
        textures: { '0': `item/rpg/${texId}`, particle: `item/rpg/${texId}` },
        elements: [
            // 블레이드
            { name:'blade',  from:[7,1,7.5],  to:[9,13,8.5], faces: allFaces([0,0,2,12]) },
            // 크로스가드
            { name:'guard',  from:[4,11,7],   to:[12,13,9],  faces: allFaces([2,10,14,12]) },
            // 핸들
            { name:'handle', from:[7,-3,7.5], to:[9,1,8.5],  faces: allFaces([0,12,2,16]) },
            // 파멜
            { name:'pommel', from:[6,-5,6.5], to:[10,-3,9.5],faces: allFaces([4,12,8,14]) },
        ],
        display: DISPLAY,
    };
}

// ─ 마법사: 지팡이 3D 모델
function staffModel(texId) {
    return {
        textures: { '0': `item/rpg/${texId}`, particle: `item/rpg/${texId}` },
        elements: [
            // 구체 (Orb)
            { name:'orb_core',  from:[6,11,6],   to:[10,15,10],  faces: allFaces([1,0,7,6]) },
            { name:'orb_glow',  from:[5.5,10.5,5.5], to:[10.5,15.5,10.5], faces: allFaces([0,0,2,2]) },
            // 막대
            { name:'rod',       from:[7.5,-3,7.5],to:[8.5,11,8.5], faces: allFaces([0,0,2,14]) },
            // 손잡이 감개
            { name:'wrap1',     from:[7,-5,7],  to:[9,-2,9],     faces: allFaces([0,12,2,14]) },
            { name:'wrap2',     from:[7.2,-1.5,7.2], to:[8.8,0.5,8.8], faces: allFaces([0,12,2,14]) },
        ],
        display: {
            ...DISPLAY,
            firstperson_righthand: { rotation:[0,-75,20], translation:[1.5,3.5,1] },
            thirdperson_righthand: { rotation:[0,90,-35], translation:[0,1,-3.5], scale:[0.85,0.85,0.85] },
        },
    };
}

// ─ 궁수: 활 (기본 텍스처 교체)
function bowModel(texId) {
    return {
        parent: 'item/bow',
        textures: { layer0: `item/rpg/${texId}`, bow: `item/rpg/${texId}` },
    };
}

function crossbowModel(texId) {
    return {
        parent: 'item/crossbow',
        textures: { layer0: `item/rpg/${texId}` },
    };
}

// ─ 힐러: 성십자 지팡이 3D 모델
function holyStaffModel(texId) {
    return {
        textures: { '0': `item/rpg/${texId}`, particle: `item/rpg/${texId}` },
        elements: [
            // 세로 막대
            { name:'rod',      from:[7.5,-3,7.5], to:[8.5,14,8.5], faces: allFaces([0,0,2,14]) },
            // 가로 십자 (수평)
            { name:'cross_h',  from:[4,11,7.5],   to:[12,13,8.5],  faces: allFaces([2,10,14,12]) },
            // 십자 위 돌출
            { name:'cross_top',from:[7.5,14,7.5], to:[8.5,16,8.5], faces: allFaces([0,0,2,2]) },
            // 구체 (중심)
            { name:'gem',      from:[6.5,12.5,7], to:[9.5,15.5,9], faces: allFaces([1,0,7,6]) },
            // 핸들
            { name:'handle',   from:[7,-5,7.5],   to:[9,-1,8.5],   faces: allFaces([0,12,2,16]) },
        ],
        display: {
            ...DISPLAY,
            firstperson_righthand: { rotation:[0,-75,20], translation:[1.5,3.5,1] },
        },
    };
}

function buildModel(type, texId) {
    if (type === 'sword')    return swordModel(texId);
    if (type === 'staff')    return staffModel(texId);
    if (type === 'bow')      return bowModel(texId);
    if (type === 'crossbow') return crossbowModel(texId);
    if (type === 'holy')     return holyStaffModel(texId);
}

// ─── 베이스 아이템 오버라이드 JSON ────────────────────────────

function buildBaseItemOverride(material, overrides) {
    const base = {
        wooden_sword:   { parent:'item/handheld', textures:{ layer0:'item/wooden_sword' } },
        iron_sword:     { parent:'item/handheld', textures:{ layer0:'item/iron_sword'   } },
        diamond_sword:  { parent:'item/handheld', textures:{ layer0:'item/diamond_sword'} },
        netherite_sword:{ parent:'item/handheld', textures:{ layer0:'item/netherite_sword'} },
        blaze_rod:      { parent:'item/generated', textures:{ layer0:'item/blaze_rod'   } },
        end_rod:        { parent:'item/generated', textures:{ layer0:'item/end_rod'     } },
        bow:            { parent:'item/bow',       textures:{ layer0:'item/bow'         } },
        crossbow:       { parent:'item/crossbow',  textures:{ layer0:'item/crossbow_standby'} },
        wooden_hoe:     { parent:'item/handheld',  textures:{ layer0:'item/wooden_hoe'  } },
        golden_hoe:     { parent:'item/handheld',  textures:{ layer0:'item/golden_hoe'  } },
        diamond_hoe:    { parent:'item/handheld',  textures:{ layer0:'item/diamond_hoe' } },
        netherite_hoe:  { parent:'item/handheld',  textures:{ layer0:'item/netherite_hoe'} },
    };
    const b = base[material] || { parent:'item/generated', textures:{ layer0:`item/${material}` } };
    return { ...b, overrides };
}

// ─── ZIP 생성 ─────────────────────────────────────────────────

function makeZip(files) {
    const entries = [], central = [];
    let off = 0;
    for (const [name, data] of Object.entries(files)) {
        const nb  = Buffer.from(name,'utf8');
        const cmp = zlib.deflateRawSync(data);
        const c   = crc32(data);
        const lh  = Buffer.alloc(30 + nb.length + cmp.length);
        lh.writeUInt32LE(0x04034b50,0); lh.writeUInt16LE(20,4); lh.writeUInt16LE(0,6);
        lh.writeUInt16LE(8,8); lh.writeUInt16LE(0,10); lh.writeUInt16LE(0,12);
        lh.writeUInt32LE(c,14); lh.writeUInt32LE(cmp.length,18); lh.writeUInt32LE(data.length,22);
        lh.writeUInt16LE(nb.length,26); lh.writeUInt16LE(0,28);
        nb.copy(lh,30); cmp.copy(lh,30+nb.length);

        const cd = Buffer.alloc(46+nb.length);
        cd.writeUInt32LE(0x02014b50,0); cd.writeUInt16LE(20,4); cd.writeUInt16LE(20,6);
        cd.writeUInt16LE(0,8); cd.writeUInt16LE(8,10); cd.writeUInt16LE(0,12); cd.writeUInt16LE(0,14);
        cd.writeUInt32LE(c,16); cd.writeUInt32LE(cmp.length,20); cd.writeUInt32LE(data.length,24);
        cd.writeUInt16LE(nb.length,28); cd.writeUInt16LE(0,30); cd.writeUInt16LE(0,32);
        cd.writeUInt16LE(0,34); cd.writeUInt16LE(0,36); cd.writeUInt32LE(0,38); cd.writeUInt32LE(off,42);
        nb.copy(cd,46);
        entries.push(lh); central.push(cd); off += lh.length;
    }
    const cb = Buffer.concat(central);
    const eocd = Buffer.alloc(22);
    eocd.writeUInt32LE(0x06054b50,0); eocd.writeUInt16LE(0,4); eocd.writeUInt16LE(0,6);
    eocd.writeUInt16LE(central.length,8); eocd.writeUInt16LE(central.length,10);
    eocd.writeUInt32LE(cb.length,12); eocd.writeUInt32LE(off,16); eocd.writeUInt16LE(0,20);
    return Buffer.concat([...entries, cb, eocd]);
}

// ─── 파일 빌드 ────────────────────────────────────────────────

const files = {};

// pack.mcmeta
files['pack.mcmeta'] = Buffer.from(JSON.stringify({
    pack: { pack_format: 46, description: '§6RPG Server§r - 무기 3D 모델 & UI' }
}, null, 2));

// 배고픔 아이콘 숨김
for (const t of ['food_empty','food_empty_hunger','food_full','food_full_hunger','food_half','food_half_hunger']) {
    files[`assets/minecraft/textures/gui/sprites/hud/${t}.png`] = transparentPng();
}

// 무기별 오버라이드 수집
const matOverrides = {}; // material -> [{predicate, model}]

for (const [id, rarity, type] of WEAPONS) {
    const [cls] = id.split('_');
    const tier  = parseInt(id.split('_')[1]) - 1;
    const cmd   = CMD_BASE[cls] + tier;
    const texId = id;
    const palette = PALETTES[rarity];

    // 텍스처 PNG
    files[`assets/minecraft/textures/item/rpg/${texId}.png`] = weaponTexturePng(palette);

    // 3D 모델 JSON
    const model = buildModel(type, texId);
    files[`assets/minecraft/models/item/rpg/${texId}.json`] = Buffer.from(JSON.stringify(model, null, 2));

    // 베이스 아이템 결정
    const typeWeapons = WEAPONS.filter(([i]) => i.startsWith(cls));
    const baseType = typeWeapons[tier] ? typeWeapons[tier][2] : type;
    let mat;
    if (baseType === 'sword')    mat = ['wooden_sword','iron_sword','iron_sword','diamond_sword','netherite_sword'][tier];
    else if (baseType==='staff') mat = ['blaze_rod','blaze_rod','end_rod','end_rod','blaze_rod'][tier];
    else if (baseType==='bow')   mat = 'bow';
    else if (baseType==='crossbow') mat = 'crossbow';
    else if (baseType==='holy')  mat = ['wooden_hoe','golden_hoe','golden_hoe','diamond_hoe','netherite_hoe'][tier];
    else mat = 'iron_sword';

    if (!matOverrides[mat]) matOverrides[mat] = [];
    matOverrides[mat].push({ predicate:{ custom_model_data: cmd }, model: `item/rpg/${texId}` });
}

// 베이스 아이템 오버라이드 JSON (오름차순 정렬 필수)
for (const [mat, overrides] of Object.entries(matOverrides)) {
    overrides.sort((a,b) => a.predicate.custom_model_data - b.predicate.custom_model_data);
    const json = buildBaseItemOverride(mat, overrides);
    files[`assets/minecraft/models/item/${mat}.json`] = Buffer.from(JSON.stringify(json, null, 2));
}

// ZIP 저장
const zip = makeZip(files);
fs.writeFileSync(outputZip, zip);

// 결과 출력
const G='\x1b[32m', C='\x1b[36m', Y='\x1b[33m', R='\x1b[0m', B='\x1b[1m';
console.log(`\n${B}${C}${'═'.repeat(45)}${R}`);
console.log(`${B}${C}  RPG 리소스팩 생성 완료!${R}`);
console.log(`${B}${C}${'═'.repeat(45)}${R}`);
console.log(`${G}  ✓ 파일: ${outputZip}${R}`);
console.log(`${G}  ✓ 크기: ${(zip.length/1024).toFixed(1)} KB${R}`);
console.log(`${G}  ✓ 3D 무기 모델: ${WEAPONS.length}개${R}`);
console.log(`${G}  ✓ 등급별 텍스처: 5등급 × 4직업 = 20종${R}`);
console.log(`${G}  ✓ 배고픔 아이콘: 투명 처리${R}`);
console.log(`\n${B}  모델 미리보기:${R}`);
console.log(`  ${Y}⚔${R}  전사 검   — 블레이드 + 크로스가드 + 핸들 3D`);
console.log(`  ${Y}🔮${R}  마법사 지팡이 — 오브 + 크리스탈 막대 3D`);
console.log(`  ${Y}🏹${R}  궁수 활   — 활/석궁 커스텀 텍스처`);
console.log(`  ${Y}✨${R}  힐러 지팡이   — 성십자 + 보석 3D`);
console.log(`\n${B}  적용 방법:${R}`);
console.log(`  1. rpg-pack.zip 을 웹에 업로드 (GitHub Release 등)`);
console.log(`  2. server/server.properties:`);
console.log(`     ${C}resource-pack=<URL>${R}`);
console.log(`     ${C}require-resource-pack=true${R}`);
console.log(`\n${B}  BlockBench으로 모델 교체하려면:${R}`);
console.log(`  ZIP 압축 해제 → assets/minecraft/models/item/rpg/ 폴더`);
console.log(`  원하는 .json 파일을 BlockBench로 열거나 교체하세요.`);
console.log(`${B}${C}${'═'.repeat(45)}${R}\n`);
