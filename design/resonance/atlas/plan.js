"use strict";

const plan = JSON.parse(document.getElementById("geometry").textContent);
const canvas = document.getElementById("map");
const pen = canvas.getContext("2d");
const range = document.getElementById("height");
const view = document.getElementById("view");
const choice = document.getElementById("material");
const readout = document.getElementById("readout");
const quantity = document.getElementById("quantity");
const trace = document.getElementById("signal");
const zone = document.getElementById("circuitZone");
const pathLabel = document.getElementById("signalPath");
const zoom = document.getElementById("zoom");
const names = new Map();
const shown = new Map();
const background = new Set();
let cellSize = 12;
let margin = 44;
if (plan.cellSize) {
    cellSize = plan.cellSize;
    margin = 58;
}
const columns = plan.high[0] - plan.low[0] + 1;
const rows = plan.high[2] - plan.low[2] + 1;
const directions = {north:"北", east:"东", west:"西", south:"南", up:"上", down:"下"};

// 从最低处向上绘制，后加入的方块会挡住它正下方的格子
function compareHeight(first, second) {
    return first[1] - second[1];
}

// 只有演算庭图纸包含信号。显示选中的线路时，也画出所有读这根线的门
function prepareSignals() {
    if (!plan.traces) {
        return;
    }
    const circuit = document.createElement("option");
    circuit.value = "logic";
    circuit.textContent = "只看电路";
    view.appendChild(circuit);
    view.value = "logic";
    document.getElementById("signals").hidden = false;
    zone.addEventListener("change", chooseBoard);
    listSignals();
}

// 两套主板只有位置相邻，按信号名区分它们的输入输出
function inZone(name) {
    if (!zone.value || !name) {
        return true;
    }
    if (zone.value === "lower") {
        return name.startsWith("下层 · ");
    }
    return !name.startsWith("下层 · ");
}

// 切换主板时一起刷新线路选项和画布
function chooseBoard() {
    trace.value = "";
    listSignals();
    showTrace();
}

// 保留第一项“全部线路”，其余按所属功能区排列
function listSignals() {
    trace.options.length = 1;
    const signals = Object.keys(plan.traces);
    signals.sort();
    for (const name of signals) {
        if (!inZone(name)) {
            continue;
        }
        const option = document.createElement("option");
        option.value = name;
        option.textContent = name + " · " + plan.traces[name].length + " 格蓝晶粉";
        trace.appendChild(option);
    }
}

// 用方块注册名合并朝向不同的同类材料
function prepare() {
    range.min = plan.low[1];
    range.max = plan.high[1];
    range.value = plan.high[1];
    if (plan.startLayer !== undefined) {
        view.value = "layer";
        range.value = plan.startLayer;
    }
    canvas.width = margin * 2 + columns * cellSize;
    canvas.height = margin * 2 + rows * cellSize;
    plan.cells.sort(compareHeight);
    for (const tile of plan.states) {
        names.set(tile.name, tile.title);
    }
    for (const name of Object.keys(plan.counts)) {
        const option = document.createElement("option");
        option.value = name;
        option.textContent = names.get(name) + " · " + plan.counts[name] + " 格";
        choice.appendChild(option);
    }
    prepareSignals();
    redraw();
}

// 某个门既能输出一路信号，也能接收一到两路输入
function accepts(cell, name) {
    if (cell[4] === name) {
        return true;
    }
    if (cell[5]) {
        return cell[5].includes(name);
    }
    return false;
}

// 顶视图只保留每列最高的非空气方块，单层图保留本层的全部非空气方块
function selectLayer() {
    shown.clear();
    background.clear();
    const maximum = Number(range.value);
    const single = view.value === "layer";
    for (const cell of plan.cells) {
        if (cell[1] > maximum || (single && cell[1] !== maximum)) {
            continue;
        }
        if (view.value === "logic" && (!cell[4] || !inZone(cell[4]))) {
            continue;
        }
        if (trace.value && !accepts(cell, trace.value)) {
            if (cell[4] && view.value === "logic") {
                background.add(cell[0] + "," + cell[2]);
            }
            continue;
        }
        const tile = plan.states[cell[3]];
        if (tile.name === "air") {
            continue;
        }
        if (choice.value && choice.value !== tile.name) {
            continue;
        }
        const key = cell[0] + "," + cell[2];
        shown.set(key, cell);
    }
}

// X 向东为正，Z 向南为正。每五格加粗，标出实际坐标
function grid() {
    pen.textAlign = "center";
    pen.textBaseline = "middle";
    pen.font = "14px Consolas, monospace";
    pen.fillStyle = "#46635c";
    pen.fillText("N ↑", canvas.width / 2, 11);
    for (let column = 0; column < columns; column = column + 1) {
        const x = plan.low[0] + column;
        if (x % 5 === 0) {
            const middle = margin + (column + 0.5) * cellSize;
            pen.fillText(x, middle, margin - 14);
            pen.fillText(x, middle, canvas.height - margin + 14);
        }
    }
    for (let row = 0; row < rows; row = row + 1) {
        const z = plan.low[2] + row;
        if (z % 5 === 0) {
            const middle = margin + (row + 0.5) * cellSize;
            pen.fillText(z, margin / 2, middle);
            pen.fillText(z, canvas.width - margin / 2, middle);
        }
    }
}

// 显示选中高度和材料的实际格数，未放置模板的格子保留底色
function redraw() {
    selectLayer();
    pen.fillStyle = "#f5f0e2";
    pen.fillRect(0, 0, canvas.width, canvas.height);
    grid();
    for (let x = plan.low[0]; x <= plan.high[0]; x = x + 1) {
        for (let z = plan.low[2]; z <= plan.high[2]; z = z + 1) {
            const left = margin + (x - plan.low[0]) * cellSize;
            const top = margin + (z - plan.low[2]) * cellSize;
            const key = x + "," + z;
            const cell = shown.get(key);
            pen.fillStyle = "#e9e5d8";
            if (x % 5 === 0 || z % 5 === 0) {
                pen.fillStyle = "#dfdcd0";
            }
            if (background.has(key)) {
                pen.fillStyle = "#b1c8cc";
            }
            if (cell) {
                pen.fillStyle = plan.states[cell[3]].color;
            }
            pen.fillRect(left, top, cellSize - 1, cellSize - 1);
            if (cell && plan.states[cell[3]].symbol) {
                pen.fillStyle = "#fffcf2";
                pen.font = 'bold 17px "Microsoft YaHei", sans-serif';
                pen.fillText(plan.states[cell[3]].symbol, left + cellSize / 2, top + cellSize / 2);
            }
            if (trace.value && cell && cell[5]) {
                pen.strokeStyle = "#142e34";
                pen.lineWidth = 2;
                pen.strokeRect(left - 2, top - 2, cellSize + 3, cellSize + 3);
            }
        }
    }
    for (const button of document.querySelectorAll("[data-level]")) {
        const matches = button.dataset.level === range.value && button.dataset.view === view.value;
        button.setAttribute("aria-pressed", String(matches));
    }
    document.getElementById("level").textContent = "Y = " + range.value;
    quantity.textContent = "图中可见 " + shown.size + " 格";
    if (plan.total) {
        quantity.textContent = quantity.textContent + " · 共 " + plan.total + " 格";
    }
    pathLabel.textContent = "";
    if (trace.value) {
        const wire = plan.traces[trace.value];
        pathLabel.textContent = wire.from + " → " + wire.to.join("、");
    }
    readout.textContent = "点按或悬停任意格子查看坐标、材料和方块状态";
}

// 将浏览器里的实际位置换算回方格坐标，适配不同屏幕缩放
function inspect(event) {
    const rect = canvas.getBoundingClientRect();
    const horizontal = (event.clientX - rect.left) * canvas.width / rect.width;
    const vertical = (event.clientY - rect.top) * canvas.height / rect.height;
    const x = plan.low[0] + Math.floor((horizontal - margin) / cellSize);
    const z = plan.low[2] + Math.floor((vertical - margin) / cellSize);
    const cell = shown.get(x + "," + z);
    if (!cell) {
        readout.textContent = "当前筛选下，这一格没有模板方块";
        return;
    }
    const tile = plan.states[cell[3]];
    let label = "X " + x + "　Y " + cell[1] + "　Z " + z + "　" + tile.title;
    const match = /facing=([a-z]+)/.exec(tile.state);
    if (match) {
        label = label + " · 朝" + directions[match[1]];
    }
    let state = tile.state;
    if (!state.includes(":")) {
        state = "minecraft:" + state;
    }
    if (cell[4]) {
        const crossing = tile.name === "sapphirelogic:wire_crossing";
        if (crossing) {
            label = label + "　下层 " + cell[4] + "　上层 " + cell[5][0];
        } else {
            label = label + "　信号 " + cell[4];
            if (cell[5] && cell[5].length > 0) {
                label = label + "　接收 " + cell[5].join("、");
            }
        }
        if (event.type === "click") {
            if (!inZone(cell[4])) {
                zone.value = "";
                listSignals();
            }
            if (crossing && trace.value === cell[4]) {
                trace.value = cell[5][0];
            } else if (trace.value === cell[4] || (crossing && trace.value === cell[5][0])) {
                trace.value = "";
            } else {
                trace.value = cell[4];
            }
            showTrace();
        }
    }
    if (plan.traces && tile.name === "sapphirelogic:sapphire_lamp" && !cell[4]) {
        label = label + "　十位中横的预留灯位，未接线";
    }
    readout.textContent = label + "　" + state;
}

// 快捷定位到水轮、桥面、屋脊或完整俯视图
function jump(event) {
    const target = event.currentTarget;
    range.value = target.dataset.level;
    trace.value = "";
    choice.value = "";
    view.value = target.dataset.view;
    redraw();
}

// 逐层移动时由原生滑块处理上下边界
function move(event) {
    const step = Number(event.currentTarget.dataset.step);
    range.value = Number(range.value) + step;
    view.value = "layer";
    redraw();
}

// 追踪时取消材料和高度限制，避免把上下台阶误画成断线
function showTrace() {
    range.value = range.max;
    choice.value = "";
    view.value = "logic";
    redraw();
}

// 放大图纸以后可以保留画布原有的细节，第二次点击恢复全宽
function changeZoom() {
    const active = canvas.parentElement.classList.toggle("large");
    zoom.setAttribute("aria-pressed", String(active));
    zoom.textContent = "放大图纸";
    if (active) {
        zoom.textContent = "适应宽度";
    }
}

zoom.addEventListener("click", changeZoom);
trace.addEventListener("change", showTrace);
range.addEventListener("input", redraw);
view.addEventListener("change", redraw);
choice.addEventListener("change", redraw);
canvas.addEventListener("pointermove", inspect);
canvas.addEventListener("click", inspect);
for (const button of document.querySelectorAll("[data-level]")) {
    button.addEventListener("click", jump);
}
for (const button of document.querySelectorAll("[data-step]")) {
    button.addEventListener("click", move);
}
prepare();
