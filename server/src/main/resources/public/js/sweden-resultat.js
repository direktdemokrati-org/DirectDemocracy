const documentUrl = 'https://data.riksdagen.se/dokument/';

function openPdf(id) {
    window.open('https://data.riksdagen.se/dokument/' + id + '.pdf');
    return;
}

function getVotesDirekt(id) {
    return new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('GET', '/api/user-votes/' + id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onload = function () {
            if (this.status === 200) {
                resolve(JSON.parse(xhr.responseText));
            } else {
                console.error('Error requesting votes:', this.status);
            }
        };
        xhr.send();
    });
}

function getVotesRiksdagen(betank_id) {
    return new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('GET', '/api/parliament-votes/' + betank_id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onload = function () {
            if (this.status === 200) {
                resolve(JSON.parse(xhr.responseText));
            } else {
                console.error('Error requesting votes:', this.status);
            }
        };
        xhr.send();
    });
}

function getParliamentVotes(betank_id) {
    return new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('GET', '/api/member-votes/' + betank_id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onload = function () {
            if (this.status === 200) {
                resolve(JSON.parse(xhr.responseText));
            } else {
                console.error('Error requesting votes:', this.status);
            }
        };
        xhr.send();
    });
}

function displayReferens(title, id) {
    const appendiceElement = appendiceTemplate.content.cloneNode(true);

    appendiceElement.querySelector('.proposal-appendice-title').textContent = title;
    appendiceElement.querySelector('.proposal-appendice-id').textContent = id;

    let link = (appendiceElement.querySelector('.proposal-appendice-link').href = documentUrl + id + '.pdf');

    return appendiceElement;
}

function displayVotes(id, votes) {
    const punkt = id.split(":")[1];
    const block = document.getElementById('direkt' + id);
    block.classList.add('relative'); // so the legend can be absolutely positioned

    const votesForDirekt = document.createElement('p');
    votesForDirekt.classList.add('text-gray-700', 'font-bold', 'text-center');
    votesForDirekt.textContent = 'Resultat på hemsidan.';

    if (votes.votesFor == -1) votes.votesFor = 0;

    if (votes.votesAgainst == -1) votes.votesAgainst = 0;
    if (votes.votesAgainst + votes.votesFor == 0) {
        votesForDirekt.textContent = 'Inga röster på hemsidan';
        block.appendChild(votesForDirekt);
        return false;
    }

    // Extract data from votes object
    const data = {
        labels: ['För', 'Emot'],
        datasets: [
            {
                data: [votes.votesFor, votes.votesAgainst],
                backgroundColor: [
                    'limegreen',
                    'salmon',
                ]
            },
        ],
    };

    // Create options for the chart
    const options = {
        responsive: true,
        tooltips: {
            callbacks: {
                label: function (tooltipItem, data) {
                    var label = data.labels[tooltipItem.index];
                    var value = data.datasets[0].data[tooltipItem.index];
                    return label + ': ' + value;
                },
            },
        },
        aspectRatio: 1.9,
        rotation: -90,
        circumference: 180,
    };

    const legendBox = document.createElement('div');
    legendBox.classList.add(
        'absolute', 'top-2','left-2','z-10',
        'inline-block', 'mb-2',
        'bg-white/90','backdrop-blur','border','border-gray-200',
        'rounded-lg','shadow','p-3','space-y-1'
    );
    legendBox.setAttribute('aria-label','Legend');

    const redBox = document.createElement('span');
    redBox.classList.add('inline-block','w-3','h-3','rounded-sm');
    redBox.style.backgroundColor = 'salmon';

    const greenBox = document.createElement('span');
    greenBox.classList.add('inline-block','w-3','h-3','rounded-sm');
    greenBox.style.backgroundColor = 'limegreen';

    const lineVotesFor = document.createElement('div');
    lineVotesFor.classList.add('flex','items-center','space-x-2','sm:text-sm', 'text-xs', 'font-bold','leading-tight','text-black');

    const labelVotesFor = document.createElement('span');
    labelVotesFor.id = punkt + "-legend-label-votes-for";
    labelVotesFor.textContent = "Ja: " + votes.votesFor;

    lineVotesFor.appendChild(greenBox);
    lineVotesFor.appendChild(labelVotesFor);
    legendBox.appendChild(lineVotesFor);

    const lineVotesAgainst = document.createElement('div');
    lineVotesAgainst.classList.add('flex','items-center','space-x-2','sm:text-sm', 'text-xs', 'font-bold','leading-tight','text-black');

    const labelVotesAgainst = document.createElement('span');
    labelVotesAgainst.id = punkt + "-legend-label-votes-against";
    labelVotesAgainst.textContent = "Nej: " + votes.votesAgainst;

    lineVotesAgainst.appendChild(redBox);
    lineVotesAgainst.appendChild(labelVotesAgainst);
    legendBox.appendChild(lineVotesAgainst);

    // Create canvas element for the chart
    const canvas = document.createElement('canvas');
    canvas.classList.add('mt-16');
    canvas.id = id + '-vote-chart';

    block.appendChild(canvas);
    block.appendChild(legendBox);
    block.appendChild(votesForDirekt);

    const ctx = canvas.getContext('2d');
    const voteChart = new Chart(ctx, {
        type: 'doughnut',
        data: data,
        options: options,
    });
    return true;
}

function displayVotesRiksdagen(id, votes) {
    const block = document.getElementById('riksdagen' + id);
    block.classList.add('relative'); // so the legend can be absolutely positioned
    const wentThroughText = document.createElement('p');
    const punkt = id.split(":")[1];
    if (votes.votesFor == 1 && votes.votesAgainst == 0 && votes.votesAbstain == 0 && votes.votesAbsent == 0) {
        const votesForDirekt = document.createElement('p');
        votesForDirekt.classList.add('text-gray-700', 'mb-2', 'font-bold', 'text-center');
        votesForDirekt.textContent = 'Ingen votering';
        wentThroughText.classList.add('text-green-700', 'font-bold', 'text-center');
        wentThroughText.textContent = 'Riksdagen godkänner förslaget';
        block.appendChild(votesForDirekt);
        block.appendChild(wentThroughText);
        return;
    }

    if (Number(votes.votesFor) > Number(votes.votesAgainst)) {
        wentThroughText.classList.add('text-green-700', 'font-bold', 'text-center');
        wentThroughText.textContent = 'Riksdagen godkänner förslaget';
    } else {
        wentThroughText.classList.add('text-red-700', 'font-bold', 'text-center');
        wentThroughText.textContent = 'Riksdagen avslår förslaget';
    }

    const riksdagenDiagramConfig = {
        segments: [
            { vote:"Ja",          count: votes.votesFor,     color: 'limegreen', label: 'Ja: ' + votes.votesFor },
            { vote:"Nej",         count: votes.votesAgainst, color: 'salmon',    label: 'Nej: ' + votes.votesAgainst },
            { vote:"Avstår",      count: votes.votesAbstain, color: 'khaki',     label: 'Avstår: ' + votes.votesAbstain },
            { vote:"Frånvarande", count: votes.votesAbsent,  color: 'lightgray', label: 'Frånvarande: ' + votes.votesAbsent },
        ],
        options: { hoverDist: 16, delayMs: 2, circleRadius: 8, padding: 4, innerRadiusStart: 135 },
    };

    // --- Chart wrapper with padding for legend ---
    const chartWrapper = document.createElement('div');
    chartWrapper.classList.add('flex', 'justify-center', 'pt-24');

    let riksdagenChart = new RiksdagenChart(chartWrapper, riksdagenDiagramConfig);
    if (isDesktop) {
        riksdagenChart.setSvgSize('475.2px', '252px');
    } else {
        riksdagenChart.setSvgSize('247.5px', '131.25px');
    }

    // --- Legend box (top-left) ---
    const legendBox = document.createElement('div');
    legendBox.classList.add(
        'absolute', 'top-2','left-2','z-10',
        'inline-block', 'mb-2',
        'bg-white/90','backdrop-blur','border','border-gray-200',
        'rounded-lg','shadow','p-3','space-y-1'
    );
    legendBox.setAttribute('aria-label','Legend');

    riksdagenDiagramConfig.segments.forEach(seg => {
        const line = document.createElement('div');
        line.classList.add('flex','items-center','space-x-2','sm:text-sm', 'text-xs', 'font-bold','leading-tight','text-black');

        const colorBox = document.createElement('span');
        colorBox.classList.add('inline-block','w-3','h-3','rounded-sm');
        colorBox.style.backgroundColor = seg.color;

        const label = document.createElement('span');
        label.id = punkt + "-legend-label-"+seg.vote;
        label.textContent = seg.label;

        line.appendChild(colorBox);
        line.appendChild(label);
        legendBox.appendChild(line);
    });

    block.appendChild(legendBox);
    block.appendChild(chartWrapper);
    block.appendChild(wentThroughText);

    return riksdagenChart;
}

function addHoverInformation(id, riksdagenChart, parliamentVotes) {
    riksdagenChart.addHoverInformation(parliamentVotes);
    const block = document.getElementById("riksdagen" + id);
    const partiSelector = document.createElement('select');
    partiSelector.classList.add(
        'absolute', 'top-2','right-2','z-10',
        'inline-block', 'mb-2',
        'bg-white/90','backdrop-blur','border','border-gray-200',
        'rounded-lg','shadow','p-3','space-y-1'
    );

    const parties = riksdagenChart.getParties();
    const allaOption = document.createElement('option');
    allaOption.value="Alla";
    allaOption.innerHTML="Alla partier";
    partiSelector.appendChild(allaOption);
    for(let i = 0; i < parties.length; i++) {
        const partiOption = document.createElement('option');
        partiOption.value=parties[i];
        partiOption.innerHTML=parties[i];
        partiSelector.appendChild(partiOption);
    }

    partiSelector.addEventListener("change", function() {
        riksdagenChart.setParti(id.split(":")[1], partiSelector.value);
    });
    block.appendChild(partiSelector);
}

function fetchCategoryVotes(id, categories) {
    return new Promise(function (resolve, reject) {
        var xhr = new XMLHttpRequest();
        xhr.open('POST', '/api/category-votes/' + id, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onload = function () {
            if (this.status === 200) {
                resolve(JSON.parse(xhr.responseText));
            } else {
                console.error('Error requesting votes:', this.status);
            }
        };
        xhr.send(JSON.stringify({
            categories: categories
        }));
    });
}

async function fetchVotesAndUpdateChart(id) {
    const block = document.getElementById('direkt' + id);
    let main = block.getElementsByClassName("main-dropdown")[0];
    if(main===undefined) {
        return; //there is no user votes
    }
    const selections = {};
    main.querySelectorAll(':scope > details').forEach(inner => {
        const values = {};
        inner.querySelectorAll('input.cat-item').forEach(cb => {
            values[cb.value] = cb.checked;
        });
        selections[inner.getAttribute('data-key')] = values;
    });
    let votes = await fetchCategoryVotes(id, selections);
    const punkt = id.split(":")[1];
    const votesForElement = document.getElementById(punkt + "-legend-label-votes-for");
    const votesAgainst = document.getElementById(punkt + "-legend-label-votes-against");
    votesForElement.textContent = "Ja: " + votes.votes_for;
    votesAgainst.textContent = "Nej: " + votes.votes_against;

    const ctx = document.getElementById(id + '-vote-chart').getContext('2d');
    const chart = Chart.getChart(ctx);

    chart.data.datasets[0].data = [votes.votes_for, votes.votes_against];
    chart.update();
    updateHypoVoteLabels(main, votes.hypo_votes);
}

function updateHypoVoteLabels(main, hypoVotes) {
    main.querySelectorAll('details.cat').forEach(cat => {
        const key = cat.dataset.key;
        cat.querySelectorAll('input.cat-item').forEach(cb => {
            const value = cb.value;
            const label = cb.closest('label');

            const old = label.querySelector('.hypo-count');
            if (old) old.remove();
            const [yes, no] = hypoVotes[key][value];

            const span = document.createElement('span');
            span.className = 'hypo-count';
            span.style.marginLeft = '6px';
            span.style.opacity = '0.7';
            span.textContent = `(${yes} / ${no})`;

            label.appendChild(span);
        });
    });
}

function addCategoryVotesSelector(id) {
    const block = document.getElementById('direkt' + id);
    const template = document.getElementById('categorySelectTemplate');
    const clone = template.content.cloneNode(true);
    const root = clone.firstElementChild;
    root.id = id;
    wireCategoryParents(root);
    root.classList.add(
        'absolute', 'top-2','right-2','z-10',
        'inline-block', 'mb-2',
        'bg-white/90','backdrop-blur','border','border-gray-200',
        'rounded-lg','shadow','p-3','space-y-1'
    );

    block.appendChild(clone);
    block.addEventListener('click', async (e) => {
        if (e.target.classList.contains('cat-item')) {
            await fetchVotesAndUpdateChart(id);
        } else if (e.target.classList.contains('ok-button')) {
            await closeFilter(id);
        }
    });
}

function closeFilter(id) {
    const block = document.getElementById('direkt' + id);
    let main = block.getElementsByClassName("main-dropdown")[0];
    main.open = false;
}

function wireCategoryParents(root) {
    root.querySelectorAll('details.cat').forEach(cat => {
        const parent = cat.querySelector('.cat-all');
        const items  = cat.querySelectorAll('.cat-item');

        parent.addEventListener('change', () => {
            items.forEach(cb => cb.checked = parent.checked);
            parent.indeterminate = false;
            fetchVotesAndUpdateChart(root.id);
        });

        cat.addEventListener('change', (e) => {
            if (!e.target.classList.contains('cat-item')) return;
            const allChecked  = [...items].every(cb => cb.checked);
            const noneChecked = [...items].every(cb => !cb.checked);
            parent.checked = allChecked;
            parent.indeterminate = !allChecked && !noneChecked;
        });

        items.forEach(cb => cb.checked = parent.checked);
    });
}
