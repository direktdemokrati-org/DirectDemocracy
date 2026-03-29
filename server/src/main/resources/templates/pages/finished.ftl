<#include "/layouts/default.ftl" />
<#macro mainContent>
    <div class="max-w-6xl mx-auto px-4 md:px-6 py-8 flex flex-col">
        <div class="mb-8">
            <h1 class="text-3xl md:text-4xl font-bold text-slate-900 mb-6 text-center">${i18n.finishedTitle}</h1>
            <div class="flex justify-center items-center gap-3 max-w-2xl mx-auto">
                <div class="flex-1 relative">
                    <input
                            type="search"
                            name="search"
                            id="searchInput"
                            placeholder="${i18n.searchPlaceholder}"
                            class="w-full px-4 py-2.5 pl-4 pr-10 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-slate-400 focus:border-transparent bg-white text-slate-900"
                    />
                    <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                        <svg class="w-5 h-5 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path>
                        </svg>
                    </div>
                </div>
                <div class="relative w-40">
                    <select
                            name="sorting"
                            id="sorting"
                            class="w-full px-4 py-2.5 pr-10 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-slate-400 focus:border-transparent appearance-none bg-white text-slate-900"
                    >
                        <option value="date">${i18n.sortDate}</option>
                        <option value="votes">${i18n.sortVotes}</option>
                        <option value="interest">${i18n.sortInterest}</option>
                    </select>
                    <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                        <svg class="w-4 h-4 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path>
                        </svg>
                    </div>
                </div>
            </div>
        </div>

        <div id="content" class="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
            <!-- Content blocks will be dynamically loaded here -->
        </div>
		<button class="w-fit self-center bg-slate-900 hover:bg-slate-800 mt-6 text-white font-medium py-2.5 px-4 rounded-lg transition-all hover:scale-[1.02]" id="more-button" onclick="nextPage()">${i18n.loadMore}</button>
    </div>
</#macro>
<#macro scripts>
	<script>
	const RESULT_PATH_PREFIX = '${resultPathPrefix}';
	const NO_FINISHED_MSG    = '${i18n.noFinished?js_string}';
	const LABEL_DATE         = '${i18n.decisionDate?js_string}';
	const LABEL_VOTES        = '${i18n.voteCount?js_string}';
	const LABEL_INTEREST     = '${i18n.interestScore?js_string}';
	const LABEL_RESULT_BTN   = '${i18n.resultButton?js_string}';

	function fetchContentData(num, search_term) {
		let sortingOption = document.getElementById("sorting").value;
		return new Promise(function(resolve, reject) {
			var xhr = new XMLHttpRequest();
			xhr.open('POST', '/api/decisions');
			xhr.setRequestHeader('Content-Type', 'application/json');
			xhr.onload = function() {
				if (xhr.status === 200) {
					resolve(JSON.parse(xhr.responseText));
				} else {
					reject('Error fetching finished data');
				}
			};
			xhr.onerror = function() {
				reject('Network error while fetching finished data');
			};
			xhr.send(JSON.stringify({
				num: num,
				search_term: search_term,
				sorting_option: sortingOption,
				finished: true
			}));
		});
	}

	function renderContentBlocks(contentData) {
		const contentContainer = document.getElementById('content');
		if (contentData.length < 15) {
			document.getElementById("more-button").classList.add("hidden");
		}
		if(contentData.length == 0 && contentContainer.children.length == 0) {
			const block = document.createElement('div');
			block.classList.add('col-span-full', 'text-center', 'py-12');
			const title = document.createElement('p');
			title.classList.add('text-lg', 'text-slate-600');
			title.textContent = NO_FINISHED_MSG;
			block.appendChild(title);
			contentContainer.appendChild(block);
			return;
		}

		contentData.forEach((data, index) => {
			const block = document.createElement('div');
			block.classList.add('content-block', 'bg-white', 'shadow-md', 'rounded-xl', 'p-6', 'border', 'border-slate-200', 'hover:shadow-lg', 'transition-shadow');
			block.setAttribute('data-id', data.id.toLowerCase());

			const title = document.createElement('h2');
			title.classList.add('text-lg', 'font-semibold', 'mb-3', 'text-slate-900');
			title.textContent = data.title;

			const date = document.createElement('p');
			date.classList.add('text-sm', 'text-slate-600', 'mb-2', 'flex', 'items-center', 'gap-1');
			date.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"></path></svg> ' + LABEL_DATE + ' ' + data.date;

			const votes = document.createElement('p');
			votes.classList.add('text-sm', 'text-slate-600', 'mb-2', 'flex', 'items-center', 'gap-1');
			votes.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0zm6 3a2 2 0 11-4 0 2 2 0 014 0zM7 10a2 2 0 11-4 0 2 2 0 014 0z"></path></svg> ' + LABEL_VOTES + ' ' + data.votes;

			const interest = document.createElement('p');
			interest.classList.add('text-sm', 'text-slate-600', 'mb-4', 'flex', 'items-center', 'gap-1');
			if (data.interestScore != null) {
				interest.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z"></path></svg> ' + LABEL_INTEREST + ' ' + data.interestScore + '/10';
			} else {
				interest.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M11.049 2.927c.3-.921 1.603-.921 1.902 0l1.519 4.674a1 1 0 00.95.69h4.915c.969 0 1.371 1.24.588 1.81l-3.976 2.888a1 1 0 00-.363 1.118l1.518 4.674c.3.922-.755 1.688-1.538 1.118l-3.976-2.888a1 1 0 00-1.176 0l-3.976 2.888c-.783.57-1.838-.197-1.538-1.118l1.518-4.674a1 1 0 00-.363-1.118l-3.976-2.888c-.784-.57-.38-1.81.588-1.81h4.914a1 1 0 00.951-.69l1.519-4.674z"></path></svg> ' + LABEL_INTEREST + ' -';
			}

			const button = document.createElement('button');
			button.classList.add('w-full', 'bg-slate-900', 'hover:bg-slate-800', 'text-white', 'font-medium', 'py-2.5', 'px-4', 'rounded-lg', 'transition-all', 'hover:scale-[1.02]');
			button.textContent = LABEL_RESULT_BTN;
			button.onclick = function() {
				location.href = RESULT_PATH_PREFIX + data.id;
			};

			block.appendChild(title);
			block.appendChild(date);
			block.appendChild(votes);
			block.appendChild(interest);
			block.appendChild(button);
			contentContainer.appendChild(block);
		});
	}

	let num = 0;
	function fetchAndRender() {
		fetchContentData(num, document.getElementById('searchInput').value)
			.then(function(data) { renderContentBlocks(data); })
			.catch(function(error) {
				console.log(error);
				document.getElementById('content').innerHTML = 'Error loading content';
			});
	}
	function nextPage() { num += 1; fetchAndRender(); }
	document.addEventListener("DOMContentLoaded", function() {
		fetchAndRender();
		document.getElementById('searchInput').addEventListener('input', function() {
			document.getElementById('content').innerHTML = '';
			document.getElementById('more-button').classList.remove('hidden');
			fetchAndRender();
		});
		document.querySelector('select[name="sorting"]').addEventListener('change', function() {
			num = 0;
			document.getElementById('content').innerHTML = '';
			document.getElementById('more-button').classList.remove('hidden');
			fetchContentData(num, document.getElementById('searchInput').value)
				.then(function(data) { renderContentBlocks(data); })
				.catch(function(error) { console.error('Error:', error); });
		});
	});
	document.getElementById('searchInput').addEventListener('input', function() { num = 0; });
	</script>
</#macro>
