<#include "/layouts/default.ftl" />

<#macro mainContent>
	<div class="max-w-4xl mx-auto px-4 md:px-6 py-8">
		<div class="mb-8 flex flex-col">
			<h1 class="text-3xl md:text-4xl font-bold text-slate-900 mb-3">EU Decision</h1>
			
			<#assign doc_urls = docUrls?eval>
			<#assign seen = []>
			<#list doc_urls as p>
				<#if !(seen?seq_contains(p))>
					<div class="bg-white rounded-xl shadow-md border border-slate-200 p-4 mb-4 flex items-center justify-between gap-3">
						<div class="flex-1 min-w-0">
							<p class="text-sm font-medium text-slate-900 truncate">Related Document</p>
							<p class="text-xs text-slate-500 mt-0.5 truncate">${p}</p>
						</div>
						<a href__="${p}" target="_blank" 
						   class="flex-shrink-0 bg-slate-900 text-white py-2 px-4 rounded-lg hover:bg-slate-800 transition-all text-sm font-medium">
							Open
						</a>
					</div>
					<#assign seen = seen + [p]>
				</#if>
			</#list>
		</div>

		<h2 class="text-2xl md:text-3xl font-bold text-slate-900 mb-6">Proposals to Vote On</h2>
		<div id="proposals" class="space-y-6 mb-12"></div>
	</div>
</#macro>

<#macro scripts>
<script>
	const proposals = JSON.parse('${proposalsJson?js_string}');
	const alreadyVoted = JSON.parse('${alreadyVoted?default("[]")}');

	function showCantVoteMessage(block, titleElement, message) {
		const votedContainer = document.createElement('div');
		votedContainer.classList.add('bg-slate-50', 'p-4', 'rounded-lg', 'text-center', 'mt-4', 'border', 'border-slate-200');
		
		const votedMessage = document.createElement('p');
		votedMessage.classList.add('text-slate-700', 'font-medium');
		
		const parts = message.split('verify your profile');
		votedMessage.appendChild(document.createTextNode(parts[0]));
		if (parts[1]) {
			const link = document.createElement('a');
			link.href = '/profil';
			link.textContent = 'verify your profile';
			link.classList.add('underline', 'text-slate-900', 'hover:text-slate-700', 'font-semibold');
			votedMessage.appendChild(link);
			votedMessage.appendChild(document.createTextNode(parts[1]));
		}
		
		votedContainer.appendChild(votedMessage);
		block.innerHTML = '';
		block.appendChild(titleElement);
		block.appendChild(votedContainer);
	}

	const container = document.getElementById('proposals');
	proposals.forEach((p, index) => {
		const block = document.createElement('div');
		block.classList.add('bg-white', 'shadow-md', 'rounded-xl', 'p-6', 'flex', 'flex-col', 'border', 'border-slate-200');

		const titleText = document.createElement('p');
		titleText.classList.add('text-lg', 'font-semibold', 'mb-2', 'text-slate-900', 'leading-relaxed');
		titleText.textContent = p.title;
		block.appendChild(titleText);

		if (p.part_label != undefined) {
			const partLabel = document.createElement('p');
			partLabel.classList.add('text-sm', 'text-slate-600', 'mb-2');
			partLabel.innerHTML = '<span class="font-medium">Part:</span> ' + p.part_label;
			block.appendChild(partLabel);
		}

		const voteId = document.createElement('p');
		voteId.classList.add('text-xs', 'text-slate-500', 'mb-4');
		voteId.textContent = 'Vote ID: ' + p.vote_id;
		block.appendChild(voteId);

		const votedStatus = alreadyVoted[index];

		if (votedStatus == 1) {
			showCantVoteMessage(block, titleText, "You have already voted on this proposal");
		} else if (votedStatus == -1) {
			showCantVoteMessage(block, titleText, "You need to be logged in to vote.");
		} else {
			const buttonGroup = document.createElement('div');
			buttonGroup.classList.add('flex', 'gap-3', 'mt-auto');

			const voteYesButton = document.createElement('button');
			voteYesButton.classList.add('flex-1', 'bg-emerald-600', 'text-white', 'py-3', 'px-6', 'rounded-lg', 'hover:bg-emerald-700', 'transition-all', 'font-semibold');
			voteYesButton.textContent = 'Vote For';
			voteYesButton.addEventListener('click', function () {
				showConfirmationBox("Are you sure you want to vote yes on this proposal?", async function() {
					let session_id = localStorage.getItem("sessionId");
					var xhr = new XMLHttpRequest();
					xhr.open('POST', "/api/vote/" + p.vote_id, true);
					xhr.setRequestHeader('Content-Type', 'application/json');
					xhr.onload = function () {
						if (xhr.status === 200) {
							var response = JSON.parse(xhr.responseText);
							var message = response.message;
							setSuccessMessage(message);
							showCantVoteMessage(block, titleText, "You have already voted on this proposal");
						} else {
							console.error('Error:', xhr.status);
						}
					};
					xhr.send(JSON.stringify({ vote: "for", sessionId: session_id }));
				}, function() {});
			});

			const voteNoButton = document.createElement('button');
			voteNoButton.classList.add('flex-1', 'bg-red-600', 'text-white', 'py-3', 'px-6', 'rounded-lg', 'hover:bg-red-700', 'transition-all', 'font-semibold');
			voteNoButton.textContent = 'Vote Against';
			voteNoButton.addEventListener('click', function () {
				showConfirmationBox("Are you sure you want to vote no on this proposal?", async function() {
					let session_id = localStorage.getItem("sessionId");
					var xhr = new XMLHttpRequest();
					xhr.open('POST', "/api/vote/" + p.vote_id, true);
					xhr.setRequestHeader('Content-Type', 'application/json');
					xhr.onload = function () {
						if (xhr.status === 200) {
							var response = JSON.parse(xhr.responseText);
							var message = response.message;
							setSuccessMessage(message);
							showCantVoteMessage(block, titleText, "You have already voted on this proposal");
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

		container.appendChild(block);
	});
</script>
</#macro>