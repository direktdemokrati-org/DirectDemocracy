<#include "/layouts/default.ftl" />

<#macro mainContent>
  <h1 class="text-2xl font-semibold mb-2">Vote results</h1>

  <#if isAdmin??>
  <div class="bg-amber-50 border border-amber-300 rounded-lg p-4 mb-6">
    <h2 class="text-base font-semibold mb-3">Admin: upcoming → finished link</h2>
    <div class="text-sm mb-3">
      <span class="font-medium">Currently linked upcoming:</span>
      <span id="admin-current-link" class="ml-2 font-mono text-xs text-gray-600">—</span>
    </div>
    <input
      id="admin-search-input"
      type="text"
      placeholder="Search upcoming proposals to link…"
      class="w-full border border-gray-300 rounded px-3 py-2 text-sm mb-2"
    />
    <div id="admin-search-results" class="space-y-1 max-h-64 overflow-y-auto"></div>
    <div id="admin-status" class="text-sm mt-2 h-4"></div>
  </div>
  </#if>

  <div id="proposals" class="space-y-8 mb-12">
    <template id="proposalTemplate">
        <div class="proposal">
            <h1 class="proposal-title"></h1>
            <div class="doc-links text-sm text-gray-600 mt-1 mb-3"></div>
            <div class="proposal-votes-container">
                <div class="proposal-riksdagen-votes"></div>
                <div class="proposal-user-votes"></div>
            </div>
        </div>
    </template>
  </div>

   <template id="categorySelectTemplate">
      <div class="category-select">
          <details class="main-dropdown">
          <summary>Filter</summary>

          <!-- VERIFIED -->
          <details class="cat" data-key="verifierad">
              <summary>
              <label><input type="checkbox" class="cat-all" checked>Verification</label>
              </summary>
              <div>
              <label><input type="checkbox" class="cat-item" value="true" checked> Verified</label><br>
              <label><input type="checkbox" class="cat-item" value="false" checked> Not verified</label><br>
              </div>
          </details>

          <!-- GENDER -->
          <details class="cat" data-key="kon">
              <summary>
              <label><input type="checkbox" class="cat-all" checked>Gender</label>
              </summary>
              <div>
              <label><input type="checkbox" class="cat-item" value="FEMALE" checked> Female</label><br>
              <label><input type="checkbox" class="cat-item" value="MALE" checked> Male</label><br>
              <label><input type="checkbox" class="cat-item" value="null" checked> Prefer not to say</label>
              </div>
          </details>

          <!-- Region -->
          <details class="cat" data-key="lokation">
              <summary>
                  <label><input type="checkbox" class="cat-all" checked>Country</label>
              </summary>
              <div>
                  <label><input type="checkbox" class="cat-item" value="AT" checked> Austria</label><br>
                  <label><input type="checkbox" class="cat-item" value="BE" checked> Belgium</label><br>
                  <label><input type="checkbox" class="cat-item" value="BG" checked> Bulgaria</label><br>
                  <label><input type="checkbox" class="cat-item" value="HR" checked> Croatia</label><br>
                  <label><input type="checkbox" class="cat-item" value="CY" checked> Cyprus</label><br>
                  <label><input type="checkbox" class="cat-item" value="CZ" checked> Czech Republic</label><br>
                  <label><input type="checkbox" class="cat-item" value="DK" checked> Denmark</label><br>
                  <label><input type="checkbox" class="cat-item" value="EE" checked> Estonia</label><br>
                  <label><input type="checkbox" class="cat-item" value="FI" checked> Finland</label><br>
                  <label><input type="checkbox" class="cat-item" value="FR" checked> France</label><br>
                  <label><input type="checkbox" class="cat-item" value="DE" checked> Germany</label><br>
                  <label><input type="checkbox" class="cat-item" value="GR" checked> Greece</label><br>
                  <label><input type="checkbox" class="cat-item" value="HU" checked> Hungary</label><br>
                  <label><input type="checkbox" class="cat-item" value="IE" checked> Ireland</label><br>
                  <label><input type="checkbox" class="cat-item" value="IT" checked> Italy</label><br>
                  <label><input type="checkbox" class="cat-item" value="LV" checked> Latvia</label><br>
                  <label><input type="checkbox" class="cat-item" value="LT" checked> Lithuania</label><br>
                  <label><input type="checkbox" class="cat-item" value="LU" checked> Luxembourg</label><br>
                  <label><input type="checkbox" class="cat-item" value="MT" checked> Malta</label><br>
                  <label><input type="checkbox" class="cat-item" value="NL" checked> Netherlands</label><br>
                  <label><input type="checkbox" class="cat-item" value="PL" checked> Poland</label><br>
                  <label><input type="checkbox" class="cat-item" value="PT" checked> Portugal</label><br>
                  <label><input type="checkbox" class="cat-item" value="RO" checked> Romania</label><br>
                  <label><input type="checkbox" class="cat-item" value="SK" checked> Slovakia</label><br>
                  <label><input type="checkbox" class="cat-item" value="SI" checked> Slovenia</label><br>
                  <label><input type="checkbox" class="cat-item" value="ES" checked> Spain</label><br>
                  <label><input type="checkbox" class="cat-item" value="SE" checked> Sweden</label><br>
                  <label><input type="checkbox" class="cat-item" value="null" checked> Prefer not to say</label>
              </div>
          </details>


          <!-- AGE -->
          <details class="cat" data-key="ålder">
              <summary>
              <label><input type="checkbox" class="cat-all" checked>Age</label>
              </summary>
              <div>
              <label><input type="checkbox" class="cat-item" value="17" checked> 0-17</label><br>
              <label><input type="checkbox" class="cat-item" value="24" checked> 18-24</label><br>
              <label><input type="checkbox" class="cat-item" value="34" checked> 25-34</label><br>
              <label><input type="checkbox" class="cat-item" value="49" checked> 35-49</label><br>
              <label><input type="checkbox" class="cat-item" value="64" checked> 50-64</label><br>
              <label><input type="checkbox" class="cat-item" value="66" checked> 65+</label><br>
              <label><input type="checkbox" class="cat-item" value="null" checked> Prefer not to say</label>
              </div>
          </details>
          <button type="button" class="ok-button">OK</button>
        </details>
      </div>
  </template>
  
</#macro>

<#macro scripts>
  <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
  <script src="/js/riksdagen-chart.js"></script>
  <script src="/js/resultat.js"></script>
  <script>
    let isDesktop = !/Mobi|Android/i.test(navigator.userAgent); //false means mobile
    const proposals = JSON.parse('${proposalsJson?js_string}');
    const userVotes = JSON.parse('${userVotes?js_string}');
    const proposalTemplate = document.getElementById('proposalTemplate');

    const container = document.getElementById('proposals');
    const riksdagenCharts = {}; // Store chart references by vote_id

    proposals.forEach(p => {
      const proposalElement = proposalTemplate.content.cloneNode(true);
      proposalElement.querySelector('.proposal-title').innerHTML = p.title + " : " + p.part_label;
      const votesContainerElement = proposalElement.querySelector('.proposal-votes-container');
      const riksdagenVotesElement = proposalElement.querySelector('.proposal-riksdagen-votes');
      const docContainer = proposalElement.querySelector('.doc-links');

      const userVotesElement = proposalElement.querySelector('.proposal-user-votes');
      let idParsed = p.vote_id;
      proposalElement.id = idParsed;
      riksdagenVotesElement.id = 'riksdagen' + idParsed;
      userVotesElement.id = 'direkt' + idParsed;
      votesContainerElement.id = 'container' + idParsed;
      container.appendChild(proposalElement);
      if(p.votes_for != null || p.votes_against != null || p.votes_abstentions != null) {
        let votesRiksdagen = {
          votesFor: p.votes_for ?? 0,
          votesAgainst: p.votes_against ?? 0,
          votesAbstain: p.votes_abstentions ?? 0,
          votesAbsent: 720 - (p.votes_for ?? 0) - (p.votes_against ?? 0) - (p.votes_abstentions ?? 0)
        };
        let riksdagenChart = displayVotesRiksdagen(idParsed, votesRiksdagen);
        if (riksdagenChart) {
          riksdagenCharts[idParsed] = riksdagenChart;
        }
      } 
      else {
        // Just display the outcome
        let outcomeText = document.createElement('p');  
        outcomeText.innerHTML = p.method + ":" + p.outcome;
        if(p.outcome=="ADOPTED") {
          outcomeText.classList.add('text-green-700', 'font-bold', 'text-center');
        }
        else{
          outcomeText.classList.add('text-red-700', 'font-bold', 'text-center');
        }
        riksdagenVotesElement.appendChild(outcomeText);
      }
      if (p.doc_url) {

        const a = document.createElement('a');
        a.href = p.doc_url;
        a.target = "_blank";
        a.rel = "noopener noreferrer";           // good security practice
        a.className = "inline-flex items-center gap-1.5 text-blue-600 hover:text-blue-800 " +
                      "font-medium transition-colors duration-150 underline underline-offset-2 " +
                      "hover:underline-offset-4";
        a.innerHTML = `
          <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" 
                  d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14" />
          </svg>
          Document / More information
        `;
        docContainer.appendChild(a);
      }

      for(var vote_id in userVotes) {
        if(vote_id == idParsed) {
          if(userVotes[vote_id]["for"] != 0 || userVotes[vote_id]["against"] != 0) {
            let userVoteData = {
              votesFor: userVotes[vote_id]["for"],
              votesAgainst: userVotes[vote_id]["against"],
            };
            displayVotes(idParsed, userVoteData);
            addCategoryVotesSelector(idParsed, p.betankande_id);
            fetchVotesAndUpdateChart(idParsed, p.betankande_id);
          } else {
            let userVoteData = {
              votesFor: 0,
              votesAgainst: -1,
            };
            displayVotes(idParsed, userVoteData);
          }
        }
      }

    });

    // Fetch MEP votes only for proposals that have a chart (not hand votes)
    proposals.forEach(p => {
      const chart = riksdagenCharts[p.vote_id];
      if (!chart) return; // Skip if no chart (hand vote)

      fetch('/api/member-votes/' + p.vote_id)
        .then(response => response.json())
        .then(mepVotes => {

          // Transform MEP votes to format expected by addHoverInformation
          const ledamotVotes = [];
          mepVotes.for.forEach(mep => {
            ledamotVotes.push({
              vote: 'Yes',
              name: mep.name,
              parti: mep.eu_party_abbr || mep.eu_party || 'Unknown',
              country: mep.country,
              profilePicUrl: mep.profile_pic_url
            });
          });

          mepVotes.against.forEach(mep => {
            ledamotVotes.push({
              vote: 'No',
              name: mep.name,
              parti: mep.eu_party_abbr || mep.eu_party || 'Unknown',
              country: mep.country,
              profilePicUrl: mep.profile_pic_url
            });
          });

          mepVotes.abstention.forEach(mep => {
            ledamotVotes.push({
              vote: 'Abstain',
              name: mep.name,
              parti: mep.eu_party_abbr || mep.eu_party || 'Unknown',
              country: mep.country,
              profilePicUrl: mep.profile_pic_url
            });
          });

          // Add absent MEPs (720 total - voted)
          const absentCount = 720 - mepVotes.for.length - mepVotes.against.length - mepVotes.abstention.length;
          for (let i = 0; i < absentCount; i++) {
            ledamotVotes.push({
              vote: 'Absent',
              name: 'Unknown',
              parti: 'Unknown',
              country: 'Unknown',
              profilePicUrl: null
            });
          }
          addHoverInformation(p.vote_id, chart, { ledamotVotes });
        })
        .catch(err => console.error('Error fetching MEP votes for ' + p.vote_id + ':', err));
    });
  </script>

  <#if isAdmin??>
  <script>
    const adminGroupId = '${groupId?js_string}';

    // Show current linked upcoming vote id (first non-null across proposals)
    const currentLink = proposals.map(p => p.upcoming_vote_id).find(v => v != null) || null;
    document.getElementById('admin-current-link').textContent = currentLink || 'None';

    const searchInput  = document.getElementById('admin-search-input');
    const resultsDiv   = document.getElementById('admin-search-results');
    const statusDiv    = document.getElementById('admin-status');
    let searchTimeout;

    searchInput.addEventListener('input', () => {
      clearTimeout(searchTimeout);
      const q = searchInput.value.trim();
      if (!q) { resultsDiv.innerHTML = ''; return; }
      searchTimeout = setTimeout(() => {
        fetch('/api/admin/search-upcoming?q=' + encodeURIComponent(q))
          .then(r => r.json())
          .then(results => {
            resultsDiv.innerHTML = '';
            if (results.length === 0) {
              resultsDiv.innerHTML = '<p class="text-xs text-gray-400 px-2">No upcoming proposals found.</p>';
              return;
            }
            results.forEach(r => {
              const div = document.createElement('div');
              div.className = 'cursor-pointer px-3 py-2 hover:bg-amber-100 rounded text-sm border border-gray-200 bg-white';
              div.innerHTML =
                '<span class="font-mono text-xs text-gray-400 mr-2">' + (r.date || '') + '</span>' +
                '<span>' + r.title + '</span>';
              div.addEventListener('click', () => linkUpcoming(r.vote_id, r.title));
              resultsDiv.appendChild(div);
            });
          })
          .catch(err => { statusDiv.textContent = 'Search error: ' + err; statusDiv.className = 'text-sm mt-2 text-red-600'; });
      }, 300);
    });

    function linkUpcoming(upcomingVoteId, title) {
      if (!confirm('Link upcoming proposal:\n"' + title + '"\n\nto this result?')) return;
      fetch('/api/admin/link-upcoming', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ finishedGroupId: adminGroupId, upcomingVoteId })
      })
      .then(r => r.json())
      .then(data => {
        statusDiv.textContent = data.message;
        statusDiv.className = 'text-sm mt-2 text-green-700';
        document.getElementById('admin-current-link').textContent = upcomingVoteId;
        resultsDiv.innerHTML = '';
        searchInput.value = '';
      })
      .catch(err => {
        statusDiv.textContent = 'Error: ' + err;
        statusDiv.className = 'text-sm mt-2 text-red-600';
      });
    }
  </script>
  </#if>
</#macro>
