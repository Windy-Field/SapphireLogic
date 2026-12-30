"use strict";

const store = JSON.parse(document.getElementById("data").textContent);
const directions = {north:"北 ↑", east:"东 →", south:"南 ↓", west:"西 ←"};
const labels = {
    line:"直线与两级非门", gap_0:"紧贴的两只非门", gap_1:"非门之间隔 1 格粉线",
    gap_2:"非门之间隔 2 格粉线", gap_5:"非门之间隔 5 格粉线",
    edge_1_1:"上升沿 · 一只非门", edge_1_3:"上升沿 · 三只非门", split_1:"等深分流 · 异或门",
    release_first:"先预约按钮释放", sample_first:"先预约首门采样", ring:"反馈时钟",
    latch:"或非锁存器 · 正常读写", latch_invalid:"或非锁存器 · 禁态解除",
    nand_latch:"与非锁存器 · 正常读写", nand_latch_invalid:"与非锁存器 · 禁态解除",
    post_gap:"接线柱 · 断开与接回",
    isolation:"并排红蓝线", torch_wall_true:"墙面火把", terrain_flat:"45 格长线", terrain_wall:"两格直墙",
    post_single_true:"四位接线柱"
};
const signals = {
    input:"输入", source:"源", wire:"粉线", first:"第一只非门", second:"第二只非门", output:"末端输出",
    light:"蓝晶灯", gate:"门输出", inverted:"反相支路", left:"左输入", right:"右输入", reset:"复位",
    set:"置位", q:"存储位 Q", other:"反相存储位", disable:"禁止", osc:"时钟输出", feedback:"反馈",
    torch:"火把", red:"红石粉", blue:"蓝晶粉", red_lamp:"直连红石灯", blue_lamp:"蓝晶灯",
    bridged_lamp:"转接红石灯", hopper_enabled:"漏斗可搬运",
    sent:"发送端", received:"接收端", near:"上坡前", far:"上坡后"
};
const changes = {east:"向东一格",south:"向南一格",up:"向上一格",repeat:"原地重建",reverse:"先放反相支路"};
const offsets = {east:[1,0,0],south:[0,0,1],up:[0,1,0],repeat:[0,0,0],reverse:[0,0,0]};
const version = document.getElementById("version");
const scenario = document.getElementById("case");
const direction = document.getElementById("front");
const period = document.getElementById("period");
const cursor = document.getElementById("cursor");
const mapFront = document.getElementById("mapFront");
const movement = document.getElementById("move");
const plot = document.getElementById("plot");
const chartLeft = 145;
const chartWidth = 900;
const svgWidth = 1065;
let selected = -1;

// 选项使用文件里的真实键值，图层只负责展示
function options(select, table) {
    select.replaceChildren();
    for (const key of Object.keys(table)) {
        const option = document.createElement("option");
        option.value = key;
        option.textContent = table[key];
        select.appendChild(option);
    }
}

// 各实验的脉冲时长和采样起点不同，给出最容易复核的窗口
function timeChoices() {
    const name = scenario.value;
    let windows = {"0,12":"第一个脉冲", "0,36":"前三次变化"};
    if (name === "line" || name === "split_1") {
        windows = {"0,11":"1 刻", "10,21":"2 刻", "20,41":"3 与 4 刻", "101,130":"20 刻", "130,150":"高低交替", "149,160":"同刻开关"};
    } else if (name.startsWith("gap_")) {
        windows = {"0,11":"1 刻", "48,59":"2 刻"};
    } else if (name.startsWith("edge_")) {
        windows = {"0,15":"一次开关", "0,48":"三次开关"};
    } else if (name === "sample_first" || name === "release_first") {
        windows = {"0,10":"1 刻", "10,20":"2 刻", "20,40":"3 与 4 刻", "42,72":"原按钮 20 刻"};
    } else if (name.includes("latch")) {
        windows = {"0,22":"常规写入与复位","22,42":"短脉冲或禁态","42,57":"再次写入与保持"};
    } else if (name === "post_gap") {
        windows = {"0,37":"拆下、转向和重新接通"};
    } else if (name === "ring") {
        windows = {"0,43":"四个周期","40,80":"关闭与重启"};
    } else if (name.startsWith("terrain_")) {
        windows = {"0,20":"断线与重接"};
    } else if (name === "isolation") {
        windows = {"0,28":"独立开关","26,46":"同时供电"};
    }
    options(period, windows);
    resetTime();
}

// 就地创建 SVG 元素，数据来自本次记录
function shape(parent, tag, attributes, text) {
    const item = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const key of Object.keys(attributes)) {
        item.setAttribute(key, attributes[key]);
    }
    if (text !== undefined) {
        item.textContent = text;
    }
    parent.appendChild(item);
    return item;
}

// 每个台阶横跨完整的一刻。红石强度也可显示在 0 到 15 之间
function pathFor(wave, row, start, end, unit) {
    const low = 76 + row * 52;
    let maximum = 1;
    for (const value of wave) {
        maximum = Math.max(maximum, parseInt(value, 16));
    }
    let path = "";
    for (let tick = start; tick <= end; tick = tick + 1) {
        const y = low - 28 * parseInt(wave[tick], 16) / maximum;
        const x = chartLeft + (tick - start) * unit;
        if (tick === start) {
            path = "M " + x + " " + y;
        } else {
            path = path + " V " + y;
        }
        path = path + " H " + (x + unit);
    }
    return path;
}

// 选择新窗口时优先定位首个输入之后的第二次采样
function resetTime() {
    if (!period.value) {
        return;
    }
    const limits = period.value.split(",");
    cursor.min = limits[0];
    cursor.max = limits[1];
    cursor.value = Number(limits[0]) + 4;
    graph();
}

// 时间滑块和图形共用一个读数位置
function graph() {
    const info = store[version.value];
    const record = info.waves[scenario.value][direction.value];
    const data = record.data;
    const start = Number(cursor.min);
    const end = Number(cursor.max);
    const unit = chartWidth / (end - start + 1);
    const fields = Object.keys(data);
    const height = 46 + fields.length * 52;
    plot.replaceChildren();
    const svg = shape(plot, "svg", {viewBox:"0 0 " + svgWidth + " " + height,role:"img","aria-label":labels[scenario.value]});
    const marker = chartLeft + (Number(cursor.value) - start) * unit;
    shape(svg, "rect", {x:marker, y:0, width:unit, height:height, class:"current"});
    for (let tick = start; tick <= end; tick = tick + 1) {
        const x = chartLeft + (tick - start) * unit;
        if (unit >= 31 || tick % 2 === 0) {
            shape(svg, "text", {x:x + unit / 2, y:26, "text-anchor":"middle"}, tick);
        }
        shape(svg, "path", {d:"M " + x + " 36 V " + height,class:"mark"});
    }
    shape(svg, "text", {x:20, y:26}, "游戏刻");
    const values = [];
    for (let index = 0; index < fields.length; index = index + 1) {
        const field = fields[index];
        const wave = data[field];
        const title = signals[field] || field;
        let style = "trace";
        if (["second","output","light","gate","q","osc","torch","red","red_lamp"].includes(field)) {
            style = "trace final";
        }
        shape(svg, "text", {x:20,y:68 + 52 * index}, title);
        shape(svg, "path", {d:pathFor(wave,index,start,end,unit),class:style});
        values.push(title + " " + parseInt(wave[Number(cursor.value)], 16));
    }
    document.getElementById("time").textContent = "第 " + cursor.value + " 刻";
    document.getElementById("values").textContent = values.join("　");
    document.getElementById("sample").textContent = "该朝向有 " + record.repeats + " / " + info.samples + " 份相同波形";
    document.getElementById("note").textContent = explanation(info, record);
}

// 注释区分真实的波形、预约顺序和测试方法
function explanation(info, record) {
    const name = scenario.value;
    if (name === "gap_1") {
        const rank = info.ranks.gap_1;
        return "三次 1 刻脉冲共得到 " + rank.known + " 组可比较的预约。上下游两只门读取本刻开始时的输入。切换朝向，可以对照末端脉冲的宽度与延迟。";
    }
    if (name === "split_1") {
        return "两路在采样点读数相同。首个短脉冲中，异或门的任务排在两路恢复任务之间且输出为 1 的样本有 " + info.xor_middle + " 个。";
    }
    if (name.endsWith("latch_invalid")) {
        return "置位和复位同时有效属于禁态。同时解除后，两路维持相同电平。切到最后一个观察窗口，检查有效输入能否重新写入。";
    }
    if (name === "post_gap") {
        return "输入保持通电。取出中间的接线柱，或把接头转向上方，接收端都会熄灭。沿原方向补回后重新接通。";
    }
    if (name === "line") {
        return "灯亮灭的时间和门输出分开记录。第 151 刻先开后关，测试器在两次操作之间另行确认粉线确实亮过。";
    }
    if (name === "sample_first" || name === "release_first") {
        return "前四次按压由测试器预约释放，宽度分别为 1、2、3、4 刻。第 44 刻使用普通蓝晶按钮。对比第一只非门的低脉冲即可判断有没有采到输入。";
    }
    return "图中为这个朝向出现最多的完整波形，示例锚点 (" + record.pos.join(", ") + ")。该朝向共出现 " + record.patterns + " 种波形。";
}

// 在波形上点选某一刻
function selectTime(event) {
    const svg = plot.querySelector("svg");
    const rect = svg.getBoundingClientRect();
    const x = (event.clientX - rect.left) * svgWidth / rect.width;
    const index = Math.floor((x - chartLeft) * (Number(cursor.max) - Number(cursor.min) + 1) / chartWidth);
    cursor.value = Number(cursor.min) + index;
    graph();
}

// 动态生成对照表的一格
function valueCell(row, value, style) {
    const cell = row.insertCell();
    cell.textContent = value;
    if (style) {
        cell.className = style;
    }
    return cell;
}

// 汇总四个朝向的首个单刻脉冲，不用平均值掩盖整组丢失
function table() {
    const info = store[version.value];
    const area = document.getElementById("directions");
    area.replaceChildren();
    document.getElementById("sites").textContent = "每格样本数 " + info.samples;
    for (const id of ["gap_0","gap_1","gap_2","gap_5","edge_1_1","edge_1_3","split_1","release_first","sample_first"]) {
        const row = area.insertRow();
        const button = document.createElement("button");
        button.textContent = labels[id] + " ↗";
        button.dataset.test = id;
        button.addEventListener("click", openTest);
        row.insertCell().appendChild(button);
        for (const count of info.results[id]) {
            let style = "absent";
            if (count > 0) {
                style = "present";
            }
            valueCell(row, count, style);
        }
    }
}

// 在同一页回到选中的波形，不访问外部网址
function openTest(event) {
    scenario.value = event.currentTarget.dataset.test;
    timeChoices();
    document.getElementById("wave").scrollIntoView();
}

// 同一格子在原址和对照位置各触发三次，另存第一对任务的预约先后
function colorKey(before, after) {
    if (before === after) {
        if (before > 0) {
            return "on";
        }
        return "off";
    }
    if (after > before) {
        return "gain";
    }
    return "loss";
}

// 按区块内的余数排列分散搭建的试验台，避免把负坐标排到网格外
function mapIndex(pos) {
    const x = (pos[0] % 16 + 16) % 16;
    const z = (pos[2] % 16 + 16) % 16;
    return z * 16 + x;
}

// 分别给上下边界和网格留出等宽的编号
function axis(parent, label) {
    const key = document.createElement("span");
    key.textContent = label;
    parent.appendChild(key);
}

// 保留每个位置的测量结果，初次打开时选中一个确实发生了变化的样本
function drawMap() {
    const info = store[version.value];
    const byPosition = new Map();
    const area = document.getElementById("matrix");
    const kind = movement.value;
    const front = mapFront.value;
    area.replaceChildren();
    let changed = 0;
    let first = -1;
    let example = -1;
    for (const cell of info.map) {
        if (cell.dir === front) {
            const index = mapIndex(cell.pos);
            byPosition.set(index, cell);
            if (first < 0) {
                first = index;
            }
            if (cell.base[0] !== cell[kind][0]) {
                changed = changed + 1;
                if (example < 0 || cell.pos[0] === -30 && cell.pos[2] === -30) {
                    example = index;
                }
            }
        }
    }
    if (!byPosition.has(selected)) {
        selected = first;
        if (example >= 0) {
            selected = example;
        }
    }
    axis(area, "Z/X");
    for (let x = 0; x < 16; x = x + 1) {
        axis(area, x);
    }
    for (let z = 0; z < 16; z = z + 1) {
        axis(area, z);
        for (let x = 0; x < 16; x = x + 1) {
            const index = z * 16 + x;
            const cell = byPosition.get(index);
            if (!cell) {
                axis(area, "·");
                continue;
            }
            const element = document.createElement("button");
            const before = cell.base[0];
            const after = cell[kind][0];
            element.className = colorKey(before, after);
            element.textContent = after;
            element.title = "(" + cell.pos.join(", ") + ") · " + before + " → " + after;
            element.dataset.index = String(index);
            element.setAttribute("aria-label", element.title);
            element.setAttribute("aria-pressed", String(selected === index));
            element.addEventListener("click", chooseCell);
            area.appendChild(element);
        }
    }
    const metric = document.getElementById("metric");
    const total = info.placements[kind];
    const number = document.createElement("b");
    number.textContent = changed + " / " + byPosition.size + " 组改变";
    metric.replaceChildren(number);
    metric.append("四个方向共 " + total.changed + " / " + info.samples * 4 + " 组改变。只保留前后都在同一区块内的电路，仍有 " + total.same + " / " + total.inside + " 组改变。");
    explainCell(byPosition.get(selected));
}

// 给键盘和鼠标相同的选点反馈
function chooseCell(event) {
    const button = event.currentTarget;
    selected = Number(button.dataset.index);
    for (const previous of document.querySelectorAll("#matrix button")) {
        previous.setAttribute("aria-pressed", String(previous === button));
    }
    for (const cell of store[version.value].map) {
        if (cell.dir === mapFront.value && mapIndex(cell.pos) === selected) {
            explainCell(cell);
            return;
        }
    }
}

// 分别呈现原始坐标、输出次数和首个上升沿的队列次序
function pointText(pos, reading) {
    let order = "无可比预约";
    if (reading[1] === "first") {
        order = "与门在先";
    }
    if (reading[1] === "second") {
        order = "反相门在先";
    }
    return "(" + pos.join(", ") + ")　" + reading[0] + " / 3 次有输出　" + order;
}

// 展开单格的复验资料
function explainCell(cell) {
    const panel = document.getElementById("inspect");
    const kind = movement.value;
    const target = [];
    for (let i = 0; i < 3; i = i + 1) {
        target.push(cell.pos[i] + offsets[kind][i]);
    }
    const first = document.createElement("p");
    first.textContent = "原址　" + pointText(cell.pos, cell.base);
    const second = document.createElement("p");
    second.textContent = "对照　" + pointText(target, cell[kind]);
    panel.replaceChildren(first, second);
    panel.append("格内数字为对照电路三次触发中实际输出的次数。队列顺序取首次触发。");
}

// 切换版本或方向时，选择该组里的实际差异
function resetMap() {
    selected = -1;
    drawMap();
}

// 汇总各版服务器采样数
function overview() {
    const container = document.getElementById("versions");
    let total = 0;
    let samples = 0;
    for (const id of Object.keys(store)) {
        const info = store[id];
        const row = container.insertRow();
        total = total + info.total;
        samples = samples + info.samples_total;
        valueCell(row, id);
        valueCell(row, info.total.toLocaleString("zh-CN"));
        valueCell(row, info.binary.differences + " / " + info.binary.tested);
        for (const move of ["east","up","south"]) {
            valueCell(row, info.placements[move].changed);
        }
    }
    document.getElementById("limits").textContent = "共 " + total.toLocaleString("zh-CN") + " 次电路搭建，" + samples.toLocaleString("zh-CN") + " 个测点读数。统计包含重复实验，不能把它直接当成随机世界的故障概率。";
}

// 游戏版本选择器联动波形、方向表和位置图
function update() {
    graph();
    table();
    resetMap();
}

// 在离线页面绑定所有可操作控件
function start() {
    const versions = {};
    for (const name of Object.keys(store)) {
        versions[name] = name;
    }
    options(version, versions);
    options(scenario, labels);
    scenario.value = "gap_1";
    options(direction, directions);
    options(mapFront, directions);
    options(movement, changes);
    version.addEventListener("change", update);
    scenario.addEventListener("change", timeChoices);
    direction.addEventListener("change", graph);
    period.addEventListener("change", resetTime);
    cursor.addEventListener("input", graph);
    plot.addEventListener("click", selectTime);
    mapFront.addEventListener("change", resetMap);
    movement.addEventListener("change", resetMap);
    timeChoices();
    overview();
    update();
}

start();
