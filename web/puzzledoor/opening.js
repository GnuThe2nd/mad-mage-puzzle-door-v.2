// The door opening, played once every square is locked in:
// the writing fades, a lens of stone closes over the pyramid, Halaster's rune appears,
// the circle burns away, the door rumbles, splits and swings open, and you walk into the dark tunnel behind it.
const openDoor = (() => {
    const door = document.getElementById('door');
    const surface = document.getElementById('surface');
    const ring = document.getElementById('ring');
    const iris = document.getElementById('iris');
    const sealDisc = document.getElementById('seal-disc');
    const sealRune = document.getElementById('seal-rune');
    const pieces = document.getElementById('pieces');

    const wait = ms => new Promise(done => setTimeout(done, ms));
    const animate = (element, frames, options) => element.animate(frames, { fill: 'forwards', ...options });

    // ---- the lens: 8 stone blades; each is a long slab whose inner edge sits r away from the middle ----
    const BLADES = 8;
    iris.innerHTML = Array.from({ length: BLADES }, (_, i) =>
        `<path class="fade" d="M-40 0 H420 V-700 H-40 Z" fill="${i % 2 ? '#7a7a7a' : '#717171'}" stroke="#3a3a3a" stroke-width="3"/>`).join('');
    const blades = [...iris.children];

    // 1 = open (blades hidden outside the ring), 0 = closed; closing also turns them a little
    function setIris(open) {
        const r = 300 * open, twist = 35 * (1 - open);
        blades.forEach((blade, i) => blade.setAttribute('transform', `rotate(${i * 360 / BLADES + twist}) translate(0 ${-r})`));
    }
    setIris(1);

    function closeIris(duration) {
        return new Promise(done => {
            const start = performance.now();
            const step = now => {
                const t = Math.min(1, (now - start) / duration);
                const eased = t < 0.5 ? 4 * t ** 3 : 1 - (-2 * t + 2) ** 3 / 2;
                setIris(1 - eased);
                if (t < 1) requestAnimationFrame(step); else done();
            };
            requestAnimationFrame(step);
        });
    }

    // ---- the shards: the closed cover and its ring, cut into broken pieces that share their edges exactly ----
    function buildShards() {
        const SAMPLES = 120, RADII = [0, 100, 210, 320], SLICES = [5, 9, 14];
        const borders = RADII.map((radius, k) => {
            const wavy = k > 0 && k < RADII.length - 1;
            const p1 = Math.random() * 6.3, p2 = Math.random() * 6.3;
            return Array.from({ length: SAMPLES }, (_, s) => {
                const a = s / SAMPLES * 2 * Math.PI;
                const r = radius + (wavy ? 9 * Math.sin(3 * a + p1) + 6 * Math.sin(7 * a + p2) : 0);
                return [Math.cos(a) * r, Math.sin(a) * r];
            });
        });
        const at = s => (s % SAMPLES + SAMPLES) % SAMPLES; // wraps round, also for a cut just before 0
        const shapes = [];
        SLICES.forEach((count, k) => {
            const cuts = Array.from({ length: count }, (_, j) => Math.round((j + (Math.random() - 0.5) * 0.6) * SAMPLES / count));
            for (let j = 0; j < count; j++) {
                const from = cuts[j], to = j + 1 < count ? cuts[j + 1] : cuts[0] + SAMPLES;
                const points = [];
                for (let s = from; s <= to; s++) points.push(borders[k][at(s)]);
                for (let s = to; s >= from; s--) points.push(borders[k + 1][at(s)]);
                shapes.push({
                    d: `M${points.map(p => p[0].toFixed(1) + ' ' + p[1].toFixed(1)).join(' L')} Z`,
                    x: points.reduce((sum, p) => sum + p[0], 0) / points.length,
                    y: points.reduce((sum, p) => sum + p[1], 0) / points.length
                });
            }
        });
        pieces.innerHTML = `<defs>${shapes.map((shape, n) => `<clipPath id="piece-${n}"><path d="${shape.d}"/></clipPath>`).join('')}</defs>`
            + shapes.map((shape, n) => `<g class="piece" style="transform-box: view-box; transform-origin: ${shape.x.toFixed(1)}px ${shape.y.toFixed(1)}px">`
                + `<g clip-path="url(#piece-${n})"><use href="#face"/></g>`
                + `<path class="crack" d="${shape.d}" fill="none" stroke="#ff7a5a" stroke-width="2.5" stroke-linejoin="round" style="opacity: 0; filter: drop-shadow(0 0 3px #ff4a2a) drop-shadow(0 0 9px #ff2a10)"/></g>`).join('')
            + `<g class="motes" style="filter: drop-shadow(0 0 4px #ff3a1a)"></g>`;
        return shapes;
    }

    // a few sparks rising from where a piece burns away
    function sparks(x, y, motes) {
        for (let i = 0; i < 5; i++) {
            const spark = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
            spark.setAttribute('cx', (x + (Math.random() - 0.5) * 50).toFixed(1));
            spark.setAttribute('cy', (y + (Math.random() - 0.5) * 50).toFixed(1));
            spark.setAttribute('r', (1.5 + Math.random() * 2.5).toFixed(1));
            spark.setAttribute('fill', '#ffc2a0');
            spark.style.transformBox = 'fill-box';
            spark.style.transformOrigin = 'center';
            motes.append(spark);
            animate(spark, [
                { transform: 'translate(0px, 0px) scale(1)', opacity: 0 },
                { opacity: 1, offset: 0.2 },
                { transform: `translate(${(Math.random() - 0.5) * 60}px, ${-60 - Math.random() * 110}px) scale(0.3)`, opacity: 0 }
            ], { duration: 1200 + Math.random() * 700, easing: 'ease-out' });
        }
    }

    // magic: the circle cracks with Halaster's red light, then piece by piece it burns away into rising sparks
    async function dissolve() {
        const shapes = buildShards();
        ring.classList.add('shattered');
        for (const element of [iris, sealDisc, sealRune]) element.style.visibility = 'hidden';
        const motes = pieces.querySelector('.motes');
        pieces.querySelectorAll('.crack').forEach(crack => animate(crack, [{ opacity: 0 }, { opacity: 1 }], { duration: 500, easing: 'ease-out' }));
        await wait(800);
        let longest = 0;
        pieces.querySelectorAll('.piece').forEach((piece, n) => {
            const delay = Math.random() * 1100;
            longest = Math.max(longest, delay + 1000);
            setTimeout(() => sparks(shapes[n].x, shapes[n].y, motes), delay + 250);
            animate(piece, [
                { transform: 'translateY(0px) scale(1)', opacity: 1, filter: 'brightness(1) drop-shadow(0 0 0px rgba(255, 60, 30, 0))' },
                { opacity: 1, filter: 'brightness(1.8) drop-shadow(0 0 10px rgba(255, 60, 30, 0.9))', offset: 0.35 },
                { transform: 'translateY(-24px) scale(0.9)', opacity: 0, filter: 'brightness(2.6) drop-shadow(0 0 18px rgba(255, 90, 40, 0))' }
            ], { duration: 1000, delay, easing: 'ease-in', fill: 'both' });
        });
        await wait(longest + 900); // let the last sparks drift away
        pieces.innerHTML = ''; // gone for good, so the door's halves below don't copy them
    }

    // ---- the tunnel behind the door: a stone corridor exactly as wide and tall as the door, drawn in the same perspective
    // the leaves swing in, so the open leaves lie along its walls. The light from the room dies the further in it goes ----
    const PERSPECTIVE = 1600; // px, how far the eye is from the door: used for both the leaves and the tunnel
    function buildTunnel() {
        const W = door.offsetWidth, H = door.offsetHeight, cx = W / 2, cy = H / 2; // the door frame, and the middle the leaves turn towards
        const STEP = 90, SECTIONS = 170, FADE = 2800;  // depth of one section of tunnel, how many, how quickly the light dies (px)
        const BLOCKS = 6;                              // stone courses across each wall, floor and ceiling
        const at = (x, y, z) => {                      // where a point z px behind the door lands on the screen
            const s = PERSPECTIVE / (PERSPECTIVE + z);
            return [cx + (x - cx) * s, cy + (y - cy) * s];
        };
        const path = points => 'M' + points.map(p => p[0].toFixed(1) + ' ' + p[1].toFixed(1)).join(' L');
        const grey = (value, dim) => { const v = Math.round(value * dim); return `rgb(${v}, ${v}, ${v})`; };
        const corners = [[0, 0], [W, 0], [W, H], [0, H]];
        // the four sides, as two corners each, with their brightness: the floor catches the most light, the ceiling the least
        const sides = [[0, 1, 62], [1, 2, 74], [3, 2, 88], [0, 3, 74]];

        // the light: many thin sections, each a little darker, so it fades smoothly into the dark
        let svg = '';
        for (let i = 0; i < SECTIONS; i++) {
            const z0 = i * STEP, z1 = z0 + STEP, dim = Math.exp(-(z0 + STEP / 2) / FADE);
            const near = corners.map(([x, y]) => at(x, y, z0)), far = corners.map(([x, y]) => at(x, y, z1));
            for (const [a, b, light] of sides) {
                const fill = grey(light, dim);
                svg += `<path d="${path([near[a], near[b], far[b], far[a]])} Z" fill="${fill}" stroke="${fill}" stroke-width="1"/>`;
            }
        }

        // the stones: rows of blocks along each side, every other row shifted by half a block like a real wall,
        // each block a slightly different shade, with dark joints between them
        const BLOCK = 5 * STEP; // how deep one block goes into the tunnel
        for (const [a, b] of sides) {
            const [ax, ay] = corners[a], [bx, by] = corners[b];
            const across = (u, z) => at(ax + (bx - ax) * u, ay + (by - ay) * u, z); // u = 0 to 1 across this side
            for (let row = 0; row < BLOCKS; row++) {
                const u0 = row / BLOCKS, u1 = (row + 1) / BLOCKS;
                for (let z0 = -(row % 2) * BLOCK / 2; z0 < SECTIONS * STEP; z0 += BLOCK) {
                    const start = Math.max(0, z0), end = Math.min(SECTIONS * STEP, z0 + BLOCK);
                    const dim = Math.exp(-(start + end) / 2 / FADE);
                    // lighter blocks fade with the light, so the far end stays calm and dark
                    const tone = Math.random() < 0.5 ? `rgba(0, 0, 0, ${(Math.random() * 0.16).toFixed(3)})` : `rgba(255, 255, 255, ${(Math.random() * 0.05 * dim).toFixed(3)})`;
                    svg += `<path d="${path([across(u0, start), across(u1, start), across(u1, end), across(u0, end)])} Z" fill="${tone}"/>`;
                    const joints = path([across(u0, end), across(u0, start), across(u1, start)]); // the row's edge, and the joint where the block starts
                    svg += `<path d="${joints}" fill="none" stroke="${grey(30, dim)}" stroke-opacity="${Math.exp(-start / 2200).toFixed(3)}" stroke-width="${(2.5 * PERSPECTIVE / (PERSPECTIVE + start)).toFixed(2)}"/>`;
                }
            }
        }
        svg += `<path d="${path(corners.map(([x, y]) => at(x, y, SECTIONS * STEP)))} Z" fill="#000"/>`; // where the light doesn't reach
        const tunnel = document.getElementById('tunnel');
        tunnel.setAttribute('viewBox', `0 0 ${W} ${H}`);
        tunnel.setAttribute('preserveAspectRatio', 'none');
        tunnel.innerHTML = svg;
    }

    // two copies of the door, each showing one half, laid exactly over the real one
    function splitDoor() {
        const halves = ['inset(0 50% 0 0)', 'inset(0 0 0 50%)'].map(clip => {
            const half = surface.cloneNode(true);
            half.removeAttribute('id');
            half.classList.add('half');
            half.style.width = surface.offsetWidth + 'px';
            half.style.height = surface.offsetHeight + 'px';
            half.style.clipPath = clip;
            door.append(half);
            return half;
        });
        surface.style.visibility = 'hidden';
        return halves;
    }

    let started = false;
    return async function playOpening() {
        if (started) return;
        started = true;
        scrollTo({ top: (door.offsetHeight - innerHeight) / 2, behavior: 'smooth' }); // the door's middle in the middle of the screen
        buildTunnel(); // now, so it fits the door's size on this screen
        document.documentElement.style.overflow = 'hidden';
        // 1. the writing fades (the squares are already locked in)
        door.classList.add('opening');
        await wait(900);
        // 2. the lens closes slowly over the pyramid, and its seams vanish into one perfect disc
        await closeIris(2600);
        blades.forEach(blade => blade.setAttribute('stroke-opacity', 0));
        await wait(500);
        sealDisc.setAttribute('opacity', 1);
        await wait(600);
        // 3. Halaster's rune appears, the door jolts
        sealRune.setAttribute('opacity', 1);
        await wait(700);
        animate(surface, [0, 2, -2, 0].map(y => ({ transform: `translateY(${y}px)` })), { duration: 180, fill: 'none' });
        await wait(1100);
        // 4. the circle cracks with red light and burns away
        await dissolve();
        // 5. the stone rumbles, and the line between the two leaves cracks open from top to bottom
        const seam = document.getElementById('seam');
        animate(surface, [0, -3, 3, -2, 2, -3, 3, -1, 1, 0].map(x => ({ transform: `translate(${x}px, ${Math.abs(x) / 2}px)` })), { duration: 800, fill: 'none' });
        animate(seam, [{ transform: 'scaleY(0)' }, { transform: 'scaleY(1)' }], { duration: 700, easing: 'ease-in' });
        await wait(800);
        seam.style.transform = 'scaleY(1)'; // as a real style, so the door's halves below copy it
        // 6. the two halves swing open, away from you
        const [left, right] = splitDoor();
        door.style.perspective = PERSPECTIVE + 'px'; // seen from the middle of the door
        left.style.transformOrigin = 'left center';
        right.style.transformOrigin = 'right center';
        const swing = { duration: 2200, easing: 'cubic-bezier(0.55, 0, 0.35, 1)' };
        animate(left, [{ transform: 'rotateY(0deg)' }, { transform: 'rotateY(80deg)' }], swing);
        animate(right, [{ transform: 'rotateY(0deg)' }, { transform: 'rotateY(-80deg)' }], swing);
        for (const half of [left, right]) {
            const shade = document.createElement('div');
            shade.className = 'shade';
            half.append(shade);
            animate(shade, [{ opacity: 0 }, { opacity: 0.65 }], swing); // turning away from the light
        }
        // 7. walk into the tunnel, slowly at first, until the dark swallows everything
        await wait(1900);
        door.style.willChange = 'transform';
        animate(door, [{ transform: 'scale(1)' }, { transform: 'scale(7)' }], { duration: 4200, easing: 'cubic-bezier(0.45, 0, 0.8, 0.45)' });
        await wait(2400);
        animate(document.getElementById('blackout'), [{ opacity: 0 }, { opacity: 1 }], { duration: 1800, easing: 'ease-in' });
    };
})();