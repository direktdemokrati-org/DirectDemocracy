class RiksdagenChart {
    /**
     * container: DOM element in which to build the donut
     * config:
     *   segments: Array of { count: Number, color: String, label: String }
     *   options (optional):
     *     width, height        (px; default 340×200)
     *     viewBox: [w, h]      (default [660,350])
     *     center: [cx, cy]     (default [330,330])
     *     circleRadius         (default 8)
     *     padding              (px; default 4)
     *     hoverDist            (px; default 12)
     *     delayMs              (ms between coloring; default 25)
     *     innerRadiusStart     (px; default 135)
     *     ringCount            (integer; default 10)
     */
    constructor(container, config) {
        this.container = container;
        const opts = config.options || {};

        // Dimensions and SVG setup
        this.width = opts.width || 340;
        this.height = opts.height || 200;
        this.viewBox = opts.viewBox || [660, 350];
        this.centerX = opts.center ? opts.center[0] : 330;
        this.centerY = opts.center ? opts.center[1] : 330;

        // Circle and layout params
        this.circleR = opts.circleRadius !== undefined ? opts.circleRadius : 5.55;
        this.padding = opts.padding !== undefined ? opts.padding : 0.48;
        this.step = 2 * this.circleR + this.padding;
        this.hoverDist = opts.hoverDist !== undefined ? opts.hoverDist : 12;
        this.hoverDistSq = this.hoverDist * this.hoverDist;
        this.delayMs = opts.delayMs !== undefined ? opts.delayMs : 25;
        this.innerRadius = opts.innerRadiusStart !== undefined ? opts.innerRadiusStart : 215;
        this.ringCount = opts.ringCount !== undefined ? opts.ringCount : 10;
        
        this.groupedLedamotVotes = {};
        this.groupedLedamotVotesByParty = {};

        // Segments to color
        this.segments = config.segments;

        // Prepare arrays for radii and counts
        this.radii = [];
        let counter = 0;

        for (let i = 0; i < this.ringCount; i++) {
            this.radii.push(this.innerRadius + i * this.step);
            let r = this.innerRadius + i * this.step;
            counter += Math.floor((Math.PI * r) / this.step);

        }
        this.radiusCounts = this.radii.map((r) => ({
            r: r,
            n: Math.floor((Math.PI * r) / this.step),
        }));
        // Create SVG and tooltip elements
        this._createSvg();
        this._createTooltip();

        // Generate circles, animate, then enable hover
        this.generateCircles();
        setTimeout(() => {
            this.animateColors().then(() => {
                this.enableProximityHover();
            });
        }, 100);
    }

    getParties() {
        //should only be called after addHoverInformation()
        return Object.keys(this.groupedLedamotVotesByParty);
    }

    addHoverInformation(ledamotVotes) {
        this.ledamotVotes = ledamotVotes.ledamotVotes;
        this.groupedLedamotVotes = ledamotVotes.ledamotVotes.reduce((acc, entry) => {
            const key = entry.vote; // "Ja" | "Nej" | "Avstår" | "Frånvarande"
            if (!acc[key]) acc[key] = [];
            acc[key].push(entry);
            return acc;
        }, {});

        this.groupedLedamotVotesByParty = ledamotVotes.ledamotVotes.reduce((acc, entry) => {
            const key = entry.parti;
            if (!acc[key]) acc[key] = [];
            acc[key].push(entry);
            return acc;
        }, {});
        
        
        const polarArray = this.circleData.map((data) => {
            const dx = data.cx - this.centerX;
            const dy = this.centerY - data.cy;
            const angle = Math.atan2(dy, dx);
            const radius = Math.hypot(dx, dy);
            return {
                elem: data.elem,
                angle,
                radius,
                data,
            };
        });
        // Sort by angle descending (π → 0), then by radius ascending
        polarArray.sort((A, B) => {
            if (A.angle !== B.angle) return B.angle - A.angle;
            return A.radius - B.radius;
        });
        
        let cursor = 0;
        for (let segment of this.segments) {
            let vote = segment.vote;
            let color = segment.color;
            let count = segment.count;
            for (let i = 0; i < count && cursor < polarArray.length; i++, cursor++) {
                const { elem, data } = polarArray[cursor];
                if (Object.prototype.hasOwnProperty.call(this.groupedLedamotVotes, vote) && this.groupedLedamotVotes[vote].length > 0) {
                    //Add hover information if we have it
                    let dude = this.groupedLedamotVotes[vote].shift();
                    data.color = color;
                    data.name = dude.name;
                    data.parti = dude.parti;
                    data.country = dude.country;
                    data.profilePicUrl = dude.profilePicUrl;
                    data.voted = dude.vote;
                } else{
                    console.error("Missing vote data for slot — this should not happen");
                }
            }
        }
    }

    _createSvg() {
        // Create SVG element inside container
        this.svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        this.svg.setAttribute('viewBox', `0 0 ${this.viewBox[0]} ${this.viewBox[1]}`);
        this.svg.setAttribute('width', this.width);
        this.svg.setAttribute('height', this.height);
        this.container.appendChild(this.svg);
    }

    _createTooltip() {
        this.tooltip = document.createElement('div');
        this.tooltip.className = 'riksdagen-chart-tooltip';
        this.tooltip.style.position = 'absolute';
        this.tooltip.style.display = 'none';
        this.tooltip.style.zIndex = '2147483647';
        this.tooltip.style.background = '#fff';
        this.tooltip.style.color = '#000';
        this.tooltip.style.border = '1px solid rgba(0,0,0,.15)';
        this.tooltip.style.borderRadius = '12px';
        this.tooltip.style.padding = '20px 24px'; 
        this.tooltip.style.boxShadow = '0 8px 24px rgba(0,0,0,.18)';
        this.tooltip.style.font = '18px/1.5 system-ui,-apple-system,Segoe UI,Roboto,Helvetica,Arial,sans-serif';
        this.tooltip.style.maxWidth = '480px'; 
        this.tooltip.style.minHeight = '120px'; 
        this.tooltip.style.pointerEvents = 'none';
        document.body.appendChild(this.tooltip);
    }

    setParti(punkt, parti) {
        let voteCount = {};
        this.segments.forEach(s => voteCount[s.vote] = 0);
        this.circleData.forEach((d) => {
            if(d.parti == parti || parti == "Alla") {
                d.elem.classList.remove("hidden");
                d.invisible = false;
                voteCount[d.voted] += 1;
            } else {
                d.elem.classList.add("hidden");
                d.invisible = true;
            }
        });

        //Modify legend
        for(const vote of Object.keys(voteCount)) {
            document.getElementById(punkt + "-legend-label-" + vote).textContent = vote + ": " + voteCount[vote];
        }

    }

    setSvgSize(width, height) {
        this.svg.style.width = width;
        this.svg.style.height = height;
    }

    generateCircles() {
        // Append exactly total = Σ n_i circles for each radius slice
        this.circleData = []; // will hold { elem, color, cx, cy }
        for (let slice of this.radiusCounts) {
            const r = slice.r;
            const count = slice.n;
            const angleStep = Math.PI / count;
            for (let k = 0; k < count; k++) {
                const angle = Math.PI - (k + 0.5) * angleStep;
                const x = this.centerX + r * Math.cos(angle);
                const y = this.centerY - r * Math.sin(angle);

                const circ = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
                circ.setAttribute('cx', x);
                circ.setAttribute('cy', y);
                circ.setAttribute('r', this.circleR);
                circ.setAttribute('fill', 'lightgray');
                this.svg.appendChild(circ);

                this.circleData.push({
                    elem: circ,
                    cx: x,
                    cy: y,
                    color: 'lightgray',
                });
            }
        }
    }

    delay(ms) {
        return new Promise((res) => setTimeout(res, ms));
    }

    async animateColors() {
        // Build polar array: { elem, angle, radiusIndex }
        const polarArray = this.circleData.map((data) => {
            const dx = data.cx - this.centerX;
            const dy = this.centerY - data.cy;
            const angle = Math.atan2(dy, dx);
            const radius = Math.hypot(dx, dy);
            return {
                elem: data.elem,
                angle,
                radius,
                data,
            };
        });

        // Sort by angle descending (π → 0), then by radius ascending
        polarArray.sort((A, B) => {
            if (A.angle !== B.angle) return B.angle - A.angle;
            return A.radius - B.radius;
        });

        // Color segments in sequence
        let cursor = 0;
        this.colorCounts = {};
        this.colorLabels = {};

        for (let seg of this.segments) {
            this.colorCounts[seg.color] = seg.count;
            this.colorLabels[seg.color] = seg.label;
        }
        for (let segment of this.segments) {
            const { vote, count, color } = segment;
            let then = Date.now();
            for (let i = 0; i < count && cursor < polarArray.length; i++, cursor++) {
                const { elem, data } = polarArray[cursor];
                elem.setAttribute('fill', color);

                if (Date.now() < then + i * this.delayMs) {
                    await this.delay(this.delayMs);
                }
            }
        }
    }

    enableProximityHover() {
        const circleArray = this.circleData;
        let currentColor = null;
        let animFramePending = false;
        let lastMouse = { x: 0, y: 0, pageX: 0, pageY: 0 };

        const showTooltip = (html, pageX, pageY) => {
            this.tooltip.innerHTML = html;

            const isMobile = window.matchMedia('(max-width: 768px)').matches ||
                            window.matchMedia('(pointer: coarse)').matches;

            if (isMobile) {
                // Centered below the diagram, accounting for scroll
                const rect = this.svg.getBoundingClientRect();
                const centerX = window.scrollX + rect.left + rect.width / 2;
                const belowY  = window.scrollY + rect.bottom/2 + rect.height/2; // 12px gap

                this.tooltip.style.left = `${centerX}px`;
                this.tooltip.style.top  = `${belowY}px`;
                this.tooltip.style.transform = 'translateX(-50%)';
            } else {
                // Follow the cursor
                this.tooltip.style.left = `${pageX - 15}px`;
                this.tooltip.style.top  = `${pageY + 8}px`;
                this.tooltip.style.transform = ''; // reset any mobile centering
            }

            this.tooltip.style.display = 'block';
        };

        const hideTooltip = () => {
            this.tooltip.style.display = 'none';
        };

        const darkenColor = (color) => {
            circleArray.forEach((d) => {
                if (d.color === color) d.elem.classList.add('riksdagen-chart-darken');
            });
        };
        const undarkenAll = () => {
            this.svg.querySelectorAll('circle.riksdagen-chart-darken').forEach((c) => c.classList.remove('riksdagen-chart-darken'));
        };

        const processHover = () => {
            animFramePending = false;
            const { x: mx, y: my, pageX, pageY } = lastMouse;

            let minDist2 = Infinity;
            let nearest = null;
            for (let data of circleArray) {
                if (data.invisible) continue;

                const dx = data.cx - mx;
                const dy = data.cy - my;
                const dist2 = dx * dx + dy * dy;
                if (dist2 < minDist2) {
                    minDist2 = dist2;
                    nearest = data;
                    if (dist2 === 0) break;
                }
            }

            if (nearest && minDist2 <= this.hoverDistSq) {
                if (nearest.color !== currentColor) {
                    undarkenAll();
                    currentColor = nearest.color;
                    darkenColor(currentColor);
                }
                if (nearest?.name && nearest?.parti && nearest?.voted) {
                    const ledamot_name = nearest?.name;
                    const parti = nearest.parti;
                    const country = nearest.country;
                    const voted = nearest.voted;
                    const img = nearest.profilePicUrl
                        ? `<img src="${nearest.profilePicUrl}" alt="" style="width:80px;height:80px;border-radius:50%;object-fit:cover;margin-right:16px;">`
                        : '';                
                    const html = `<div style="
                        display: flex; 
                        align-items: flex-start; 
                        gap: 12px; 
                        padding: 12px; 
                        border: 1px solid #ddd; 
                        border-radius: 8px; 
                        background-color: #fafafa; 
                        box-shadow: 0 2px 5px rgba(0,0,0,0.05);
                        max-width: 400px;
                        font-family: Arial, sans-serif;
                    ">
                        ${img ? `<div style="flex-shrink: 0;">${img}</div>` : ''}
                        <div style="display: flex; flex-direction: column; gap: 4px;">
                            <div style="font-weight: 600; font-size: 1.1em;">${ledamot_name}</div>
                            <div style="word-wrap: break-word; font-weight: 500; color: #555;">
                                <span style="font-weight: 600; color: #333;">Party:</span> ${parti}
                            </div>
                            ${country ? `<div style="font-weight: 500; color: #555;"><span style="font-weight: 600; color: #333;">Country:</span> ${country}</div>` : ''}
                            <div style="font-weight: 500; color: #555;">
                                <span style="font-weight: 600; color: #333;">Voted:</span> ${voted}
                            </div>
                        </div>
                    </div>`;
                    showTooltip(html, pageX, pageY);
                }
            } else {
                if (currentColor !== null) {
                    undarkenAll();
                    hideTooltip();
                    currentColor = null;
                }
            }
        };

        this.svg.addEventListener('mousemove', (evt) => {
            const pt = this.svg.createSVGPoint();
            pt.x = evt.clientX;
            pt.y = evt.clientY;
            const svgP = pt.matrixTransform(this.svg.getScreenCTM().inverse());
            lastMouse.x = svgP.x;
            lastMouse.y = svgP.y;
            lastMouse.pageX = evt.pageX;
            lastMouse.pageY = evt.pageY;

            if (!animFramePending) {
                animFramePending = true;
                requestAnimationFrame(processHover);
            }
        });

        this.svg.addEventListener('mouseleave', () => {
            if (currentColor !== null) {
                undarkenAll();
                hideTooltip();
                currentColor = null;
            }
        });
    }
}

/* EXAMPLE

    const riksdagenDiagramConfig = {
        segments: [
            { count: 80, color: "cornflowerblue", label: "Blue Group: 80" },
            { count: 50, color: "orange", label: "Orange Group: 50" },
            { count: 70, color: "limegreen", label: "Green Group: 70" }
        ],
        options: {
            hoverDist: 16,
            delayMs: 2
        }
    };

    document.addEventListener("DOMContentLoaded", function(event) {        
        // Create chart
        const containerA = document.getElementById("donut1-container");
        new RiksdagenChart(containerA, riksdagenDiagramConfig);
    });

*/
