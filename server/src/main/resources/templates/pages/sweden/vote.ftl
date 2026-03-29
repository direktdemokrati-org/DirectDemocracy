<#include "/layouts/default.ftl" />
<#macro mainContent>
	<div class="max-w-4xl mx-auto px-4 md:px-6 py-8">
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

			<button class="bg-slate-900 text-white py-2.5 px-6 rounded-lg hover:bg-slate-800 transition-all font-medium mb-6 w-fit self-center"
				onclick="openPdf('${betankandeId}')" target="_blank">Läs betänkande dokument</button>
		</div>

		<h2 class="text-2xl md:text-3xl font-bold text-slate-900 mb-6">Förslag i betänkandet</h2>
		<div id="forslag" class="space-y-6 mb-12"></div>

		<h2 class="text-2xl md:text-3xl font-bold text-slate-900 mb-6">Tillhörande motioner och propositioner</h2>
        <div id="content" class="grid md:grid-cols-2 gap-3"></div>
	</div>
</#macro>
<#macro scripts>
	<script>
	function openPdf(id) {
		window.open("https://data.riksdagen.se/dokument/" + id + ".pdf");
	}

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

	function createVoteBlock(title, id, alreadyVoted) {
		const block = document.createElement('div');
		block.classList.add('bg-white', 'shadow-md', 'rounded-xl', 'p-6', 'flex', 'flex-col', 'border', 'border-slate-200');

		const title_text = document.createElement('p');
		title_text.classList.add('text-lg', 'font-semibold', 'mb-4', 'text-slate-900', 'leading-relaxed');
		title_text.innerHTML = title;
		block.append(title_text);

		function showCantVoteMessage(message) {
		    const votedContainer = document.createElement('div');
		    votedContainer.classList.add('bg-slate-50', 'p-4', 'rounded-lg', 'text-center', 'mt-4', 'border', 'border-slate-200');

		    const votedMessage = document.createElement('p');
		    votedMessage.classList.add('text-slate-700', 'font-medium');

		    const parts = message.split('verifiera din profil');
		    votedMessage.appendChild(document.createTextNode(parts[0]));
		    if (parts[1]) {
				const link = document.createElement('a');
				link.href = '/profil';
				link.textContent = 'verifiera din profil';
				link.classList.add('underline', 'text-slate-900', 'hover:text-slate-700', 'font-semibold');
				votedMessage.appendChild(link);
				votedMessage.appendChild(document.createTextNode(parts[1]));
		    }

		    votedContainer.appendChild(votedMessage);
		    block.innerHTML = '';
		    block.appendChild(title_text);
		    block.appendChild(votedContainer);
		}

		if (alreadyVoted  == 1) {
			showCantVoteMessage("Du har redan röstat på det här förslaget");
		} else if (alreadyVoted == -1) {
			showCantVoteMessage("Du behöver vara inloggad för att rösta.");
		}
		else if (alreadyVoted == -2) {
			showCantVoteMessage("Du behöver verifiera din profil innan du kan rösta.");
		}
		else {
			const buttonGroup = document.createElement('div');
			buttonGroup.classList.add('flex', 'gap-3', 'mt-6');

			const voteYesButton = document.createElement('button');
			voteYesButton.classList.add('flex-1', 'bg-emerald-600', 'text-white', 'py-3', 'px-6', 'rounded-lg', 'hover:bg-emerald-700', 'transition-all', 'font-semibold');
			voteYesButton.textContent = 'Rösta för';
			voteYesButton.addEventListener('click', function () {
				showConfirmationBox("Är du säker på att du vill rösta ja till det här förslag?", async function() {
					let session_id = localStorage.getItem("sessionId");
					var xhr = new XMLHttpRequest();
					xhr.open('POST', "/api/vote/" + id, true);
					xhr.setRequestHeader('Content-Type', 'application/json');
					xhr.onload = function () {
						if (xhr.status === 200) {
							var response = JSON.parse(xhr.responseText);
							var message = response.message;
							setSuccessMessage(message);
							showCantVoteMessage("Du har redan röstat på det här förslaget");
						} else {
							console.error('Error:', xhr.status);
						}
					};
					xhr.send(JSON.stringify({ vote: "for", sessionId: session_id }));
				}, function() {});
		});

			const voteNoButton = document.createElement('button');
			voteNoButton.classList.add('flex-1', 'bg-red-600', 'text-white', 'py-3', 'px-6', 'rounded-lg', 'hover:bg-red-700', 'transition-all', 'font-semibold');
			voteNoButton.textContent = 'Rösta nej';
			voteNoButton.addEventListener('click', function () {
				showConfirmationBox("Är du säker på att du vill rösta nej till det här förslag?", async function() {
					let session_id = localStorage.getItem("sessionId");
					var xhr = new XMLHttpRequest();
					xhr.open('POST', "/api/vote/" + id, true);
					xhr.setRequestHeader('Content-Type', 'application/json');
					xhr.onload = function () {
						if (xhr.status === 200) {
							var response = JSON.parse(xhr.responseText);
							var message = response.message;
							setSuccessMessage(message);
							showCantVoteMessage("Du har redan röstat på det här förslaget");
						} else {
							console.error('Error:', xhr.status);
						}
					};
					xhr.send(JSON.stringify({ vote: "against", sessionId: session_id }));
				}, function() {});
			});

			buttonGroup.appendChild(voteYesButton);
			buttonGroup.appendChild(voteNoButton);
			block.appendChild(buttonGroup);
		}
		return block;
	}

	let betank_id = '${betankandeId}';
	let motioner_ids = JSON.parse('${motionIds?default("[]")}');
	let motioner_titles = JSON.parse('${motionTitles?default("[]")}');
	let prop_ids = JSON.parse('${propIds?default("[]")}');
	let prop_titles = JSON.parse('${propTitles?default("[]")}');
	let forslag_texts = JSON.parse('${forslagTexts?default("[]")}');
	let already_voted = JSON.parse('${alreadyVoted?default("[]")}');
	const contentContainer = document.getElementById('content');
	const forslagContainer = document.getElementById('forslag');
	for (let i = 0; i < forslag_texts.length; i++) {
		const block = createVoteBlock(forslag_texts[i], betank_id + ":" + i, already_voted[i]);
		forslagContainer.appendChild(block);
	}
	for (let i = 0; i < motioner_ids.length; i++) {
		const block = displayReferens("Motion: " + motioner_titles[i], motioner_ids[i]);
		contentContainer.appendChild(block);
	}
	for (let i = 0; i < prop_ids.length; i++) {
		const block = displayReferens("Proposition: " + prop_titles[i], prop_ids[i]);
		contentContainer.appendChild(block);
	}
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
