<#include "/layouts/default.ftl" />

<#macro mainContent>
    <div class="mx-auto px-4 md:px-6 py-8">
        <div class="mb-8 flex flex-col">
            <h1 class="text-3xl md:text-4xl font-bold text-slate-900 mb-3">${betankandeTitle}</h1>
            <p class="text-slate-600 text-lg mb-4">${betankandeDate}</p>

            <#if admin??>
                <div class="bg-slate-100 rounded-xl p-4 mb-4 space-y-2 text-sm">
                    <button class="bg-slate-900 text-white py-2 px-4 rounded-lg hover:bg-slate-800 transition-all" onclick="generateAiSummary('${betankandeId}')" target="_blank">Generate AI summary</button>
                    <#if ai_model??><p class="text-slate-700">Model: ${ai_model}</p></#if>
                    <#if stats??><p class="text-slate-700">${stats}</p></#if>
                    <#if token_stats??><p class="text-slate-700">${token_stats}</p></#if>
                    <#if createdAt??><p class="text-slate-700">Created at: ${createdAt}</p></#if>
                    <#if updatedAt??><p class="text-slate-700">Updated at: ${updatedAt}</p></#if>
                </div>
            </#if>

            <#if aiSummaryHtml?? && aiSummaryHtml?has_content>
                <div class="bg-white rounded-xl shadow-md border border-slate-200 p-6 mb-6">
                    <div class="flex flex-wrap items-center gap-2 mb-4">
                        <span class="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wide px-3 py-1.5 rounded-full bg-purple-100 text-purple-700">
                            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                                <path d="M12 2l1.8 4.6L18 8.4l-4.2 1.8L12 15l-1.8-4.8L6 8.4l4.2-1.8L12 2z"/>
                            </svg>
                            AI-genererad sammanfattning
                        </span>
                        <span class="inline-flex items-center gap-1 text-xs font-medium px-3 py-1.5 rounded-full bg-slate-100 text-slate-700">
                            Allmänintresse: ${interestScore!"Inte tillgängligt"}/10
                        </span>
                        <span class="text-xs text-slate-500">Kan innehålla fel — kontrollera mot källorna.</span>
                    </div>

                    <div id="ai-summary-wrap" class="relative">
                        <div id="ai-summary" class="ai-summary ai-collapsed text-slate-700">
                            ${aiSummaryHtml}
                        </div>
                        <div id="ai-summary-fade" class="ai-fade pointer-events-none"></div>
                    </div>

                    <div class="mt-4">
                        <button id="ai-summary-toggle" class="text-slate-900 hover:text-slate-700 font-semibold text-sm">
                            Visa mer →
                        </button>
                    </div>
                </div>
            <#else>
                <div class="bg-slate-50 rounded-xl border border-slate-200 p-6 mb-6">
                    <p class="text-slate-500 italic">
                        Det finns ingen AI-sammanfattning för detta betänkande.
                    </p>
                </div>
            </#if>

            <button class="bg-slate-900 text-white py-2.5 px-6 rounded-lg hover:bg-slate-800 transition-all font-medium mb-6 self-center"
                onclick="openPdf('${betankandeId}')" target="_blank">Läs betänkande dokument</button>
        </div>

        <h2 class="text-2xl md:text-3xl font-bold text-slate-900 mb-6">Förslag i betänkandet</h2>
        <div id="proposals" class="space-y-8 mb-12">
            <template id="proposalTemplate">
                <div class="proposal">
                    <h1 class="proposal-title"></h1>
                    <div class="proposal-votes-container">
                        <div class="proposal-riksdagen-votes"></div>
                        <div class="proposal-user-votes"></div>
                    </div>
                </div>
            </template>
        </div>

        <h2 class="text-2xl md:text-3xl font-bold text-slate-900 mb-6">Tillhörande motioner och propositioner</h2>
        <div id="proposalAppendices" class="grid md:grid-cols-2 gap-3">
            <template id="proposalAppendiceTemplate">
                <div class="proposal-appendice">
                    <div class="proposal-appendice-title font-bold"></div>
                    <div class="proposal-appendice-id"></div>
                    <div class="proposal-appendice-buttons">
                        <a class="proposal-appendice-link" target="_blank">Läs</a>
                    </div>
                </div>
            </template>
        </div>
    </div>

    <template id="categorySelectTemplate">
        <div class="category-select">
            <details class="main-dropdown">
            <summary>Filter</summary>

            <!-- VERIFIERAD -->
            <details class="cat" data-key="verifierad">
                <summary>
                <label><input type="checkbox" class="cat-all" checked>Verifiering</label>
                </summary>
                <div>
                <label><input type="checkbox" class="cat-item" value="true" checked> Verifierad</label><br>
                <label><input type="checkbox" class="cat-item" value="false" checked> Inte verifierad </label><br>
                </div>
            </details>

            <!-- KÖN -->
            <details class="cat" data-key="kon">
                <summary>
                <label><input type="checkbox" class="cat-all" checked>Kön</label>
                </summary>
                <div>
                <label><input type="checkbox" class="cat-item" value="FEMALE" checked> Kvinna</label><br>
                <label><input type="checkbox" class="cat-item" value="MALE" checked> Man</label><br>
                <label><input type="checkbox" class="cat-item" value="null" checked> Vill inte säga</label>
                </div>
            </details>

            <!-- Region -->
            <details class="cat" data-key="lokation">
                <summary>
                <label><input type="checkbox" class="cat-all" checked>Region</label>
                </summary>
                <div>
                    <label><input type="checkbox" class="cat-item" value="AB" checked> Stockholm</label><br>
                    <label><input type="checkbox" class="cat-item" value="C" checked> Uppsala</label><br>
                    <label><input type="checkbox" class="cat-item" value="D" checked> Sörmland</label><br>
                    <label><input type="checkbox" class="cat-item" value="E" checked> Östergötland</label><br>
                    <label><input type="checkbox" class="cat-item" value="F" checked> Jönköping</label><br>
                    <label><input type="checkbox" class="cat-item" value="G" checked> Kronoberg</label><br>
                    <label><input type="checkbox" class="cat-item" value="H" checked> Kalmar</label><br>
                    <label><input type="checkbox" class="cat-item" value="I" checked> Gotland</label><br>
                    <label><input type="checkbox" class="cat-item" value="K" checked> Blekinge</label><br>
                    <label><input type="checkbox" class="cat-item" value="M" checked> Skåne</label><br>
                    <label><input type="checkbox" class="cat-item" value="N" checked> Halland</label><br>
                    <label><input type="checkbox" class="cat-item" value="O" checked> Västra Götaland</label><br>
                    <label><input type="checkbox" class="cat-item" value="S" checked> Värmland</label><br>
                    <label><input type="checkbox" class="cat-item" value="T" checked> Örebro</label><br>
                    <label><input type="checkbox" class="cat-item" value="U" checked> Västmanland</label><br>
                    <label><input type="checkbox" class="cat-item" value="W" checked> Dalarna</label><br>
                    <label><input type="checkbox" class="cat-item" value="X" checked> Gävleborg</label><br>
                    <label><input type="checkbox" class="cat-item" value="Y" checked> Västernorrland</label><br>
                    <label><input type="checkbox" class="cat-item" value="Z" checked> Jämtland-Härjedalen</label><br>
                    <label><input type="checkbox" class="cat-item" value="AC" checked> Västerbotten</label><br>
                    <label><input type="checkbox" class="cat-item" value="BD" checked> Norrbotten</label><br>
                    <label><input type="checkbox" class="cat-item" value="null" checked> Vill inte säga</label>
                </div>
            </details>

            <!-- ÅLDER -->
            <details class="cat" data-key="ålder">
                <summary>
                <label><input type="checkbox" class="cat-all" checked>Ålder</label>
                </summary>
                <div>
                <label><input type="checkbox" class="cat-item" value="17" checked> 0-17</label><br>
                <label><input type="checkbox" class="cat-item" value="24" checked> 18-24</label><br>
                <label><input type="checkbox" class="cat-item" value="34" checked> 25-34</label><br>
                <label><input type="checkbox" class="cat-item" value="49" checked> 35-49</label><br>
                <label><input type="checkbox" class="cat-item" value="64" checked> 50-64</label><br>
                <label><input type="checkbox" class="cat-item" value="66" checked> 65+</label><br>
                <label><input type="checkbox" class="cat-item" value="null" checked> Vill inte säga</label>
                </div>
            </details>
            <button type="button" class="ok-button">OK</button>
            </details>
        </div>
    </template>

</#macro>

<#macro head>
    <style>
        [id^="tooltip-"] {
            position: absolute;
            pointer-events: none;
            padding: 6px 10px;
            background: rgba(0, 0, 0, 0.75);
            color: white;
            border-radius: 4px;
            font-size: 0.9rem;
            white-space: nowrap;
            display: none;
            z-index: 1000;
        }
    </style>
</#macro>

<div id="halfCircleTooltip" style="
    position: absolute;
    pointer-events: none;
    padding: 6px 10px;
    background: rgba(0, 0, 0, 0.75);
    color: white;
    border-radius: 4px;
    font-size: 0.9rem;
    display: none;
    z-index: 1000;
"></div>

<#macro scripts>
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <script src="/js/riksdagen-chart.js"></script>
    <script src="/js/sweden-resultat.js"></script>
    <script>
        function displayReferens(title, id) {
            const block = document.createElement('div');
            block.classList.add('bg-white', 'rounded-lg', 'p-4', 'border', 'border-slate-200', 'hover:border-slate-300', 'transition-all', 'flex', 'items-center', 'justify-between', 'gap-3', 'min-w-0', 'overflow-hidden');

            const textContainer = document.createElement('div');
            textContainer.classList.add('flex-1', 'min-w-0');

            const title_text = document.createElement('p');
            title_text.classList.add('text-sm', 'font-medium', 'text-slate-900', 'truncate');
            title_text.textContent = title;

            const id_text = document.createElement('p');
            id_text.classList.add('text-xs', 'text-slate-500', 'mt-0.5');
            id_text.textContent = id;

            textContainer.appendChild(title_text);
            textContainer.appendChild(id_text);

            const openPdfButton = document.createElement('button');
            openPdfButton.classList.add('flex-shrink-0', 'bg-slate-900', 'text-white', 'py-2', 'px-4', 'rounded-lg', 'hover:bg-slate-800', 'transition-all', 'text-sm', 'font-medium');
            openPdfButton.textContent = 'Läs';
            openPdfButton.addEventListener('click', function() {
                openPdf(id.replace("/", "").replace(":", "").replace(".json", ""));
            });

            block.appendChild(textContainer);
            block.appendChild(openPdfButton);
            return block;
        }

        function openPdf(id) {
            window.open("https://data.riksdagen.se/dokument/" + id + ".pdf");
        }

        const proposalsContainer = document.getElementById('proposals');
        const proposalTemplate = document.getElementById('proposalTemplate');

        const appendicesContainer = document.getElementById('proposalAppendices');
        const appendiceTemplate = document.getElementById('proposalAppendiceTemplate');

        let betank_id = '${betankandeId}';
        let motioner_ids = JSON.parse('${motionIds?default("[]")}');
        let motioner_titles = JSON.parse('${motionTitles?default("[]")}');
        let prop_ids = JSON.parse('${propIds?default("[]")}');
        let prop_titles = JSON.parse('${propTitles?default("[]")}');
        let proposalTexts = JSON.parse('${forslagTexts?default("[]")}');

        let isDesktop = !/Mobi|Android/i.test(navigator.userAgent);
        document.addEventListener("DOMContentLoaded", () => {
            for (let i = 0; i < proposalTexts.length; i++) {
                let idParsed = betank_id + ':' + i;

                const proposalElement = proposalTemplate.content.cloneNode(true);

                trimmedText = proposalTexts[i].replace(/^(\s*<br\s*\/?>)+/i, '');

                proposalElement.querySelector('.proposal-title').innerHTML = trimmedText;

                const votesContainerElement = proposalElement.querySelector('.proposal-votes-container');
                const riksdagenVotesElement = proposalElement.querySelector('.proposal-riksdagen-votes');
                const userVotesElement = proposalElement.querySelector('.proposal-user-votes');
                proposalElement.id = idParsed;
                riksdagenVotesElement.id = 'riksdagen' + idParsed;
                userVotesElement.id = 'direkt' + idParsed;
                votesContainerElement.id = 'container' + idParsed;
                proposalsContainer.appendChild(proposalElement);

                getVotesDirekt(idParsed).then( function (votesUsers) {
                    if(displayVotes(idParsed, votesUsers)) {
                        addCategoryVotesSelector(idParsed);
                        fetchVotesAndUpdateChart(idParsed);
                    }
                });

                getVotesRiksdagen(idParsed).then(function (votesRiksdagen) {
                    let riksdagenChart = displayVotesRiksdagen(idParsed, votesRiksdagen);
                    getParliamentVotes(idParsed).then(function (parliamentVotes) {
                        if(riksdagenChart !== undefined) {
                            addHoverInformation(idParsed, riksdagenChart, parliamentVotes);
                        }
                    });
                });
            }

            for (let i = 0; i < motioner_ids.length; i++) {
                const element = displayReferens('Motion: ' + motioner_titles[i], motioner_ids[i]);
                appendicesContainer.appendChild(element);
            }

            for (let i = 0; i < prop_ids.length; i++) {
                const element = displayReferens('Proposition: ' + prop_titles[i], prop_ids[i]);
                appendicesContainer.appendChild(element);
            }
        });
    </script>

    <script>
		(function () {
		const wrap  = document.getElementById('ai-summary-wrap');
		const body  = document.getElementById('ai-summary');
		const fade  = document.getElementById('ai-summary-fade');
		const btn   = document.getElementById('ai-summary-toggle');
		if (!wrap || !body || !btn) return;

		body.querySelectorAll('p').forEach(p => {
			const lines = p.textContent.split(/\r?\n/);
			const bullets = lines.filter(l => /^[-–•]\s+/.test(l.trim()))
								.map(l => l.trim().replace(/^[-–•]\s+/, ''));
			if (bullets.length) {
			const prose = lines.filter(l => !/^[-–•]\s+/.test(l.trim()))
								.join(' ').trim();
			const parts = [];
			if (prose) parts.push('<p>' + prose + '</p>');
			parts.push('<ul>' + bullets.map(li => '<li>' + li + '</li>').join('') + '</ul>');
			p.outerHTML = parts.join('');
			}
		});

		btn.addEventListener('click', () => {
			const collapsed = body.classList.toggle('ai-collapsed');
			if (collapsed) {
			fade.style.display = 'block';
			btn.textContent = 'Visa mer →';
			} else {
			fade.style.display = 'none';
			btn.textContent = 'Visa mindre ←';
			}
		});

		const needsCollapse = body.scrollHeight > 320;
		if (!needsCollapse) {
			btn.style.display = 'none';
			fade.style.display = 'none';
			body.classList.remove('ai-collapsed');
		}
		})();
	</script>

    <script>
        function generateAiSummary(betankandeId) {
            fetch("/api/generate_ai_summary", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ betankandeId })
            })
            .then(response => response.text().then(data => ({ status: response.status, message: data })))
            .then(({ status, message }) => {
                if (status === 200) {
                    setSuccessMessage(message);
                } else {
                    setErrorMessage(message);
                }
            })
            .catch(error => {
                console.error("Error:", error);
                setErrorMessage("Ett oväntat fel inträffade. Försök igen senare.");
            });
        }
    </script>
</#macro>
