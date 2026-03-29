<#include "/layouts/default.ftl" />
<#macro mainContent>
    <div class="max-w-6xl mx-auto px-4 md:px-6 py-8 flex flex-col">
        <div class="mb-8">
            <h1 class="text-3xl md:text-4xl font-bold text-slate-900 mb-6 text-center">Motioner / Propositioner</h1>

            <!-- Tabs -->
            <div class="flex justify-center mb-6">
                <div class="inline-flex rounded-lg border border-slate-300 p-1 bg-white">
                    <button id="tab-motioner" onclick="switchTab('motioner')" class="px-4 py-2 rounded-md text-sm font-medium transition-all bg-slate-900 text-white">
                        Motioner
                    </button>
                    <button id="tab-propositioner" onclick="switchTab('propositioner')" class="px-4 py-2 rounded-md text-sm font-medium transition-all text-slate-600 hover:text-slate-900">
                        Propositioner
                    </button>
                </div>
            </div>

            <div class="flex justify-center items-center gap-3 max-w-2xl mx-auto">
                <div class="flex-1 relative">
                    <input
                            type="search"
                            name="search"
                            id="searchInput"
                            placeholder="Sok dokument..."
                            class="w-full px-4 py-2.5 pl-4 pr-10 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-slate-400 focus:border-transparent bg-white text-slate-900"
                    />
                    <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                        <svg class="w-5 h-5 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path>
                        </svg>
                    </div>
                </div>
            </div>

            <!-- Shared filters (both tabs) -->
            <div class="mt-6 max-w-4xl mx-auto">
                <div class="flex flex-wrap gap-4 justify-center">
                    <!-- Time filter: from -->
                    <div class="relative">
                        <label for="dateFrom" class="absolute -top-2 left-2 bg-white px-1 text-xs text-slate-500">Från</label>
                        <input type="date" id="dateFrom" onchange="applyFilters()" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-400 cursor-pointer" />
                    </div>

                    <!-- Time filter: to -->
                    <div class="relative">
                        <label for="dateTo" class="absolute -top-2 left-2 bg-white px-1 text-xs text-slate-500">Till</label>
                        <input type="date" id="dateTo" onchange="applyFilters()" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-400 cursor-pointer" />
                    </div>

                    <!-- Passed filter -->
                    <div class="relative">
                        <select id="passedFilter" onchange="applyFilters()" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-400 appearance-none pr-10 cursor-pointer">
                            <option value="">Beslutsstatus</option>
                            <option value="passed">Bifallen</option>
                            <option value="not_passed">Avslagen</option>
                        </select>
                        <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                            <svg class="w-4 h-4 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path>
                            </svg>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Filters for motioner only -->
            <div id="motion-filters" class="mt-4 max-w-4xl mx-auto">
                <div class="flex flex-wrap gap-4 justify-center">
                    <!-- Party filter -->
                    <div class="relative">
                        <select id="partyFilter" onchange="applyFilters()" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-400 appearance-none pr-10 cursor-pointer">
                            <option value="">Alla partier</option>
                        </select>
                        <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                            <svg class="w-4 h-4 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path>
                            </svg>
                        </div>
                    </div>

                    <!-- Author filter (custom dropdown) -->
                    <div class="relative" id="authorDropdownContainer">
                        <button type="button" onclick="toggleAuthorDropdown()" id="authorDropdownBtn" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-400 pr-10 cursor-pointer text-left min-w-[200px]">
                            <span id="authorDropdownLabel">Alla författare</span>
                        </button>
                        <div class="absolute inset-y-0 right-0 flex items-center pr-3 pointer-events-none">
                            <svg class="w-4 h-4 text-slate-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path>
                            </svg>
                        </div>
                        <div id="authorDropdownList" class="hidden absolute top-full left-0 mt-1 w-full min-w-[300px] max-h-64 overflow-y-auto bg-white border border-slate-300 rounded-lg shadow-lg z-50">
                            <!-- Options will be populated here -->
                        </div>
                    </div>

                    <!-- Clear filters button -->
                    <button id="clearFilters" onclick="clearFilters()" class="px-4 py-2.5 rounded-lg border border-slate-300 bg-white text-slate-600 hover:bg-slate-50 transition-colors hidden">
                        Rensa filter
                    </button>
                </div>
            </div>
        </div>

        <p id="total-count" class="text-center text-slate-500 mb-4 hidden"></p>
        <div id="content" class="grid md:grid-cols-2 lg:grid-cols-3 gap-6">
            <!-- Content blocks will be dynamically loaded here -->
        </div>
        <button class="w-fit self-center bg-slate-900 hover:bg-slate-800 mt-6 text-white font-medium py-2.5 px-4 rounded-lg transition-all hover:scale-[1.02]" id="more-button" onclick="nextPage()">Ladda fler</button>
    </div>
</#macro>
<#macro scripts>
    <script>
    let isLoggedIn = ${loggedIn?string('true', 'false')};
    let currentTab = 'motioner';
    let num = 0;
    let selectedAuthor = '';
    let selectedParty = '';
    let selectedDateFrom = '';
    let selectedDateTo = '';
    let selectedPassed = '';
    let filterData = null;
    let authorOffset = 0;
    let authorsList = [];

    function switchTab(tab) {
        currentTab = tab;
        num = 0;
        selectedAuthor = '';
        selectedParty = '';

        // Update tab styling
        const motionerTab = document.getElementById('tab-motioner');
        const propositionerTab = document.getElementById('tab-propositioner');
        const motionFilters = document.getElementById('motion-filters');

        if (tab === 'motioner') {
            motionerTab.classList.add('bg-slate-900', 'text-white');
            motionerTab.classList.remove('text-slate-600', 'hover:text-slate-900');
            propositionerTab.classList.remove('bg-slate-900', 'text-white');
            propositionerTab.classList.add('text-slate-600', 'hover:text-slate-900');
            motionFilters.classList.remove('hidden');
        } else {
            propositionerTab.classList.add('bg-slate-900', 'text-white');
            propositionerTab.classList.remove('text-slate-600', 'hover:text-slate-900');
            motionerTab.classList.remove('bg-slate-900', 'text-white');
            motionerTab.classList.add('text-slate-600', 'hover:text-slate-900');
            motionFilters.classList.add('hidden');
        }

        // Reset tab-specific filter dropdowns
        document.getElementById('partyFilter').value = '';
        document.getElementById('authorDropdownLabel').textContent = 'Alla författare';
        updateClearButton();

        // Clear and reload content
        document.getElementById('content').innerHTML = '';
        document.getElementById('more-button').classList.remove('hidden');
        document.getElementById('total-count').classList.add('hidden');
        fetchAndRender();
    }

    function fetchContentData(num, search_term) {
        const endpoint = currentTab === 'motioner' ? '/api/motioner' : '/api/propositioner';
        return new Promise(function(resolve, reject) {
            var xhr = new XMLHttpRequest();
            xhr.open('POST', endpoint);
            xhr.setRequestHeader('Content-Type', 'application/json');
            xhr.onload = function() {
                if (xhr.status === 200) {
                    resolve(JSON.parse(xhr.responseText));
                } else {
                    reject('Error fetching data');
                }
            };
            xhr.onerror = function() {
                reject('Network error');
            };
            var payload = {
                num: num,
                search_term: search_term,
                date_from: selectedDateFrom,
                date_to: selectedDateTo,
                passed_filter: selectedPassed
            };
            if (currentTab === 'motioner') {
                payload.author_filter = selectedAuthor;
                payload.party_filter = selectedParty;
            }
            xhr.send(JSON.stringify(payload));
        });
    }

    function fetchMotionFilters() {
        return new Promise(function(resolve, reject) {
            var xhr = new XMLHttpRequest();
            xhr.open('GET', '/api/motion-filters');
            xhr.onload = function() {
                if (xhr.status === 200) {
                    resolve(JSON.parse(xhr.responseText));
                } else {
                    reject('Error fetching filters');
                }
            };
            xhr.onerror = function() {
                reject('Network error');
            };
            xhr.send();
        });
    }

    function renderFilters(data) {
        filterData = data;

        // Populate party dropdown
        const partySelect = document.getElementById('partyFilter');
        partySelect.innerHTML = '<option value="">Alla partier</option>';
        data.parties.forEach(function(party) {
            const countObj = data.partyMotionCounts.find(p => p.party === party.abbreviation);
            const count = countObj ? countObj.count : 0;
            const option = document.createElement('option');
            option.value = party.abbreviation;
            option.textContent = party.abbreviation + ' - ' + party.name + ' (' + count + ')';
            partySelect.appendChild(option);
        });

        // Load initial authors
        loadMoreAuthors();
    }

    function fetchAuthors(offset, limit) {
        return new Promise(function(resolve, reject) {
            var xhr = new XMLHttpRequest();
            xhr.open('GET', '/api/motion-authors?offset=' + offset + '&limit=' + limit);
            xhr.onload = function() {
                if (xhr.status === 200) {
                    resolve(JSON.parse(xhr.responseText));
                } else {
                    reject('Error fetching authors');
                }
            };
            xhr.onerror = function() {
                reject('Network error');
            };
            xhr.send();
        });
    }

    function loadMoreAuthors() {
        fetchAuthors(authorOffset, 20).then(function(authors) {
            authorsList = authorsList.concat(authors);
            authorOffset += authors.length;
            renderAuthorDropdown(authors.length >= 20);
        }).catch(function(error) {
            console.log('Error loading authors:', error);
        });
    }

    let authorDropdownOpen = false;
    let hasMoreAuthors = true;

    function toggleAuthorDropdown() {
        authorDropdownOpen = !authorDropdownOpen;
        const dropdownList = document.getElementById('authorDropdownList');
        if (authorDropdownOpen) {
            dropdownList.classList.remove('hidden');
        } else {
            dropdownList.classList.add('hidden');
        }
    }

    function closeAuthorDropdown() {
        authorDropdownOpen = false;
        document.getElementById('authorDropdownList').classList.add('hidden');
    }

    function selectAuthor(name) {
        selectedAuthor = name;
        document.getElementById('authorDropdownLabel').textContent = name || 'Alla författare';
        closeAuthorDropdown();
        applyFilters();
    }

    function renderAuthorDropdown(hasMore) {
        hasMoreAuthors = hasMore;
        const dropdownList = document.getElementById('authorDropdownList');

        dropdownList.innerHTML = '';

        // "Alla författare" option
        const allOption = document.createElement('div');
        allOption.classList.add('px-4', 'py-2', 'hover:bg-slate-100', 'cursor-pointer', 'text-slate-900');
        allOption.textContent = 'Alla författare';
        allOption.onclick = function() { selectAuthor(''); };
        if (selectedAuthor === '') {
            allOption.classList.add('bg-slate-50', 'font-medium');
        }
        dropdownList.appendChild(allOption);

        // Author options
        authorsList.forEach(function(author) {
            const option = document.createElement('div');
            option.classList.add('px-4', 'py-2', 'hover:bg-slate-100', 'cursor-pointer', 'text-slate-900', 'flex', 'items-center', 'gap-2');

            if (author.profilePicUrl) {
                const img = document.createElement('img');
                img.src = author.profilePicUrl;
                img.classList.add('w-6', 'h-6', 'rounded-full', 'object-cover');
                img.alt = '';
                option.appendChild(img);
            }

            const text = document.createElement('span');
            text.classList.add('flex-1', 'truncate');
            text.textContent = author.name + (author.parti ? ' (' + author.parti + ')' : '') + ' - ' + author.motionCount + ' motioner';
            option.appendChild(text);

            option.onclick = function() { selectAuthor(author.name); };

            if (selectedAuthor === author.name) {
                option.classList.add('bg-slate-50', 'font-medium');
            }
            dropdownList.appendChild(option);
        });

        // "Ladda fler" button
        if (hasMore) {
            const loadMoreOption = document.createElement('div');
            loadMoreOption.classList.add('px-4', 'py-2', 'hover:bg-slate-100', 'cursor-pointer', 'text-blue-600', 'font-medium', 'border-t', 'border-slate-200', 'text-center');
            loadMoreOption.textContent = 'Ladda fler...';
            loadMoreOption.onclick = function(e) {
                e.stopPropagation();
                loadMoreAuthors();
            };
            dropdownList.appendChild(loadMoreOption);
        }
    }

    // Close dropdown when clicking outside
    document.addEventListener('click', function(e) {
        const container = document.getElementById('authorDropdownContainer');
        if (container && !container.contains(e.target)) {
            closeAuthorDropdown();
        }
    });

    function updateClearButton() {
        if (selectedParty || selectedAuthor || selectedDateFrom || selectedDateTo || selectedPassed) {
            document.getElementById('clearFilters').classList.remove('hidden');
        } else {
            document.getElementById('clearFilters').classList.add('hidden');
        }
    }

    function applyFilters() {
        selectedParty = document.getElementById('partyFilter').value;
        selectedDateFrom = document.getElementById('dateFrom').value;
        selectedDateTo = document.getElementById('dateTo').value;
        selectedPassed = document.getElementById('passedFilter').value;
        // selectedAuthor is already set by selectAuthor()

        updateClearButton();

        num = 0;
        document.getElementById('content').innerHTML = '';
        document.getElementById('more-button').classList.remove('hidden');
        fetchAndRender();
    }

    function clearFilters() {
        selectedParty = '';
        selectedAuthor = '';
        selectedDateFrom = '';
        selectedDateTo = '';
        selectedPassed = '';
        document.getElementById('partyFilter').value = '';
        document.getElementById('authorDropdownLabel').textContent = 'Alla författare';
        document.getElementById('dateFrom').value = '';
        document.getElementById('dateTo').value = '';
        document.getElementById('passedFilter').value = '';
        document.getElementById('clearFilters').classList.add('hidden');
        num = 0;
        document.getElementById('content').innerHTML = '';
        document.getElementById('more-button').classList.remove('hidden');
        document.getElementById('total-count').classList.add('hidden');
        fetchAndRender();
    }

    function resetAuthorsList() {
        authorOffset = 0;
        authorsList = [];
        loadMoreAuthors();
    }

    function getBeslutId(data) {
        return currentTab === 'motioner' ? 'MOTION' + data.id : 'PROP' + data.id;
    }

    function fetchDocVotes(ids) {
        return new Promise(function(resolve, reject) {
            var xhr = new XMLHttpRequest();
            xhr.open('POST', '/api/doc-votes');
            xhr.setRequestHeader('Content-Type', 'application/json');
            xhr.onload = function() {
                if (xhr.status === 200) {
                    resolve(JSON.parse(xhr.responseText));
                } else {
                    resolve({});
                }
            };
            xhr.onerror = function() { resolve({}); };
            xhr.send(JSON.stringify({ ids: ids }));
        });
    }

    function voteOnDoc(beslutId, voteType, card) {
        if (!isLoggedIn) return;
        var xhr = new XMLHttpRequest();
        xhr.open('POST', '/api/vote/' + encodeURIComponent(beslutId), true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onload = function() {
            if (xhr.status === 200) {
                var response = JSON.parse(xhr.responseText);
                setSuccessMessage(response.message);
                // Update UI: disable buttons and refresh count
                var voteRow = card.querySelector('.vote-row');
                if (voteRow) {
                    voteRow.querySelectorAll('button').forEach(function(btn) {
                        btn.disabled = true;
                        btn.classList.add('opacity-50', 'cursor-not-allowed');
                        btn.classList.remove('hover:text-emerald-600', 'hover:text-red-600');
                    });
                }
                // Refresh vote count for this card
                fetchDocVotes([beslutId]).then(function(votes) {
                    var info = votes[beslutId];
                    if (info) {
                        var countEl = card.querySelector('.vote-count');
                        if (countEl) countEl.textContent = (info.votesFor > 0 || info.votesAgainst > 0) ? (info.votesFor - info.votesAgainst) : '0';
                    }
                });
            }
        };
        xhr.send(JSON.stringify({ vote: voteType }));
    }

    function createVoteWidget(beslutId, card) {
        var widget = document.createElement('div');
        widget.classList.add('vote-row', 'absolute', 'top-3', 'right-3', 'flex', 'flex-col', 'items-center', 'gap-0');

        var upBtn = document.createElement('button');
        upBtn.type = 'button';
        upBtn.innerHTML = '<svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 15l7-7 7 7"></path></svg>';
        upBtn.classList.add('p-0.5', 'rounded', 'text-slate-400', 'hover:text-emerald-600', 'transition-colors');
        upBtn.title = 'Rösta för';

        var count = document.createElement('span');
        count.classList.add('vote-count', 'text-xs', 'font-semibold', 'text-slate-600', 'leading-none');
        count.textContent = '0';

        var downBtn = document.createElement('button');
        downBtn.type = 'button';
        downBtn.innerHTML = '<svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path></svg>';
        downBtn.classList.add('p-0.5', 'rounded', 'text-slate-400', 'hover:text-red-600', 'transition-colors');
        downBtn.title = 'Rösta emot';

        if (!isLoggedIn) {
            upBtn.addEventListener('click', function() {
                setErrorMessage('Du behöver logga in för att rösta.');
            });
            downBtn.addEventListener('click', function() {
                setErrorMessage('Du behöver logga in för att rösta.');
            });
        } else {
            upBtn.addEventListener('click', function() { voteOnDoc(beslutId, 'for', card); });
            downBtn.addEventListener('click', function() { voteOnDoc(beslutId, 'against', card); });
        }

        widget.appendChild(upBtn);
        widget.appendChild(count);
        widget.appendChild(downBtn);

        return widget;
    }

    function renderContentBlocks(contentData) {
        const contentContainer = document.getElementById('content');
        if (contentData.length < 20) {
            document.getElementById("more-button").classList.add("hidden");
        }

        if(contentData.length == 0 && contentContainer.children.length == 0) {
            const block = document.createElement('div');
            block.classList.add('col-span-full', 'text-center', 'py-12');
            const title = document.createElement('p');
            title.classList.add('text-lg', 'text-slate-600');
            title.textContent = currentTab === 'motioner' ? "Inga motioner hittades." : "Inga propositioner hittades.";
            block.appendChild(title);
            contentContainer.appendChild(block);
            return;
        }

        contentData.forEach((data, index) => {
            const block = document.createElement('div');
            block.classList.add('content-block', 'bg-white', 'shadow-md', 'rounded-xl', 'p-6', 'border', 'border-slate-200', 'hover:shadow-lg', 'transition-shadow', 'relative');

            // Vote widget (top-right corner)
            var beslutId = getBeslutId(data);
            block.dataset.beslutId = beslutId;
            var voteWidget = createVoteWidget(beslutId, block);
            block.appendChild(voteWidget);

            const humanId = document.createElement('p');
            humanId.classList.add('text-sm', 'font-mono', 'text-slate-500', 'mb-2', 'pr-8');
            humanId.textContent = data.humanId || '';

            const title = document.createElement('h2');
            title.classList.add('text-lg', 'font-semibold', 'mb-3', 'text-slate-900', 'line-clamp-3');
            title.textContent = data.title || 'Utan titel';

            block.appendChild(humanId);
            block.appendChild(title);

            if (currentTab === 'motioner' && data.author) {
                const author = document.createElement('p');
                author.classList.add('text-sm', 'text-slate-600', 'mb-2', 'flex', 'items-center', 'gap-1');
                author.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path></svg> ' + data.author;
                block.appendChild(author);
            }

            if (data.publicerad && data.publicerad !== null) {
                const date = document.createElement('p');
                date.classList.add('text-sm', 'text-slate-600', 'mb-2', 'flex', 'items-center', 'gap-1');
                date.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"></path></svg> ' + data.publicerad;
                block.appendChild(date);
            }

            if (data.numYrkanden != null) {
                const yrkanden = document.createElement('p');
                yrkanden.classList.add('text-sm', 'text-slate-600', 'mb-2', 'flex', 'items-center', 'gap-1');
                yrkanden.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2"></path></svg> ' + data.numYrkanden + ' yrkanden';
                block.appendChild(yrkanden);
            }

            // Show passed/not-passed badges
            if (data.hasPassed || data.hasNotPassed) {
                const badgeContainer = document.createElement('div');
                badgeContainer.classList.add('flex', 'gap-2', 'mb-2', 'flex-wrap');
                if (data.hasPassed) {
                    const passedBadge = document.createElement('span');
                    passedBadge.classList.add('text-xs', 'font-medium', 'px-2.5', 'py-0.5', 'rounded-full', 'bg-green-100', 'text-green-800');
                    passedBadge.textContent = 'Bifallen';
                    badgeContainer.appendChild(passedBadge);
                }
                if (data.hasNotPassed) {
                    const notPassedBadge = document.createElement('span');
                    notPassedBadge.classList.add('text-xs', 'font-medium', 'px-2.5', 'py-0.5', 'rounded-full', 'bg-red-100', 'text-red-800');
                    notPassedBadge.textContent = 'Avslagen';
                    badgeContainer.appendChild(notPassedBadge);
                }
                block.appendChild(badgeContainer);
            }

            // Show connected betänkanden for motioner
            if (currentTab === 'motioner' && data.betankanden && data.betankanden.length > 0) {
                const betContainer = document.createElement('div');
                betContainer.classList.add('mb-4', 'text-sm');

                const betLabel = document.createElement('p');
                betLabel.classList.add('text-slate-500', 'mb-1', 'flex', 'items-center', 'gap-1');
                betLabel.innerHTML = '<svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"></path></svg> Betänkanden:';
                betContainer.appendChild(betLabel);

                data.betankanden.forEach(function(bet) {
                    const link = document.createElement('a');
                    link.href = '/resultat/' + encodeURIComponent(bet.id);
                    link.classList.add('block', 'text-blue-600', 'hover:text-blue-800', 'hover:underline', 'truncate', 'ml-5');
                    link.textContent = bet.humanId;
                    link.title = bet.title || '';
                    betContainer.appendChild(link);
                });

                block.appendChild(betContainer);
            }

            const button = document.createElement('a');
            button.href = 'https://data.riksdagen.se/dokument/' + data.id + '.pdf';
            button.target = '_blank';
            button.classList.add('w-full', 'bg-slate-900', 'hover:bg-slate-800', 'text-white', 'font-medium', 'py-2.5', 'px-4', 'rounded-lg', 'transition-all', 'hover:scale-[1.02]', 'inline-block', 'text-center', 'mt-auto');
            button.textContent = 'Visa PDF';

            block.appendChild(button);
            contentContainer.appendChild(block);
        });

        // Fetch vote data for all rendered cards
        var beslutIds = contentData.map(function(data) { return getBeslutId(data); });
        if (beslutIds.length > 0) {
            fetchDocVotes(beslutIds).then(function(votes) {
                for (var key in votes) {
                    var info = votes[key];
                    var card = contentContainer.querySelector('[data-beslut-id="' + key + '"]');
                    if (card) {
                        var countEl = card.querySelector('.vote-count');
                        if (countEl) {
                            var net = (info.votesFor > 0 || info.votesAgainst > 0) ? (info.votesFor - info.votesAgainst) : '0';
                            countEl.textContent = net;
                        }
                        if (info.alreadyVoted) {
                            card.querySelectorAll('.vote-row button').forEach(function(btn) {
                                btn.disabled = true;
                                btn.classList.add('opacity-50', 'cursor-not-allowed');
                                btn.classList.remove('hover:text-emerald-600', 'hover:text-red-600');
                            });
                        }
                    }
                }
            });
        }
    }

    function fetchAndRender() {
        fetchContentData(num, document.getElementById('searchInput').value)
            .then(function(response) {
                var contentData = response.data;
                var totalCount = response.totalCount;

                // Show total count
                var countEl = document.getElementById('total-count');
                countEl.textContent = totalCount + ' träffar';
                countEl.classList.remove('hidden');

                renderContentBlocks(contentData);
            })
            .catch(function(error) {
                console.log(error);
                document.getElementById('content').innerHTML = 'Error loading content';
            });
    }

    function nextPage() {
        num += 1;
        fetchAndRender();
    }

    document.addEventListener("DOMContentLoaded", function() {
        // Fetch party filters
        fetchMotionFilters()
            .then(function(data) {
                renderFilters(data);
            })
            .catch(function(error) {
                console.log('Error loading filters:', error);
            });

        fetchAndRender();
        const searchInput = document.getElementById('searchInput');
        let debounceTimer;
        searchInput.addEventListener('input', function(event) {
            clearTimeout(debounceTimer);
            debounceTimer = setTimeout(function() {
                num = 0;
                document.getElementById('content').innerHTML = '';
                document.getElementById('more-button').classList.remove('hidden');
                fetchAndRender();
            }, 300);
        });
    });
    </script>
</#macro>
