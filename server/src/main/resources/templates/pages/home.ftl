<#include "/layouts/home.ftl" />
<#macro mainContent>
    <!-- Hero Section -->
    <section class="w-full min-h-[45vh] flex flex-col justify-center items-center bg-white">
        <div class="text-center space-y-6 px-6 max-w-3xl">
            <h1 class="text-4xl md:text-5xl font-bold tracking-tight text-slate-900">
                ${i18n.homeBigDomainName}
            </h1>
            <p class="text-slate-600 text-xl md:text-2xl leading-relaxed">
                ${i18n.homeHeroSubtitle}
            </p>
            <div class="flex flex-col sm:flex-row gap-4 justify-center pt-4">
                <a href="${upcomingPath}"
                   class="inline-flex h-12 items-center justify-center rounded-lg bg-slate-900 px-8 text-base font-medium text-white shadow-lg hover:bg-slate-800 transition-all hover:scale-[1.02]">
                    ${i18n.homeHeroUpcomingBtn}
                </a>
                <a href="#learn-more-section"
                   class="inline-flex h-12 items-center justify-center rounded-lg border-2 border-slate-300 bg-white px-8 text-base font-medium text-slate-700 hover:bg-slate-50 transition-all">
                    ${i18n.homeHeroLearnMoreBtn}
                </a>
            </div>
        </div>
    </section>

    <!-- How it works -->
    <section class="bg-slate-50 border-y border-slate-200" id="learn-more-section">
        <div class="max-w-6xl mx-auto py-16 md:py-24 px-6">
            <div class="grid md:grid-cols-2 gap-12 lg:gap-20 items-center">
                <div class="space-y-6">
                    <span class="inline-block px-3 py-1 bg-slate-200 text-slate-700 text-sm font-medium rounded-full">
                        ${i18n.homeHowTag}
                    </span>
                    <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                        ${i18n.homeHowTitle}
                    </h2>
                    <p class="text-slate-600 text-lg leading-relaxed">
                        ${i18n.homeHowDesc}
                    </p>
                    <ul class="space-y-3 text-slate-600">
                        <li class="flex items-start gap-3">
                            <span class="flex-shrink-0 w-6 h-6 bg-emerald-100 text-emerald-700 rounded-full flex items-center justify-center text-sm font-bold">1</span>
                            <span>${i18n.homeHowStep1}</span>
                        </li>
                        <li class="flex items-start gap-3">
                            <span class="flex-shrink-0 w-6 h-6 bg-emerald-100 text-emerald-700 rounded-full flex items-center justify-center text-sm font-bold">2</span>
                            <span>${i18n.homeHowStep2}</span>
                        </li>
                        <li class="flex items-start gap-3">
                            <span class="flex-shrink-0 w-6 h-6 bg-emerald-100 text-emerald-700 rounded-full flex items-center justify-center text-sm font-bold">3</span>
                            <span>${i18n.homeHowStep3}</span>
                        </li>
                    </ul>
                </div>
                <div class="hidden md:block">
                    <picture>
                        <source srcset="/diagram.svg" media="(min-width: 768px)" />
                        <img src="/diagram-mobile.svg" alt="${i18n.homeDiagramAlt}" class="w-full" />
                    </picture>
                </div>
            </div>
        </div>
    </section>

    <!-- Donation Section -->
    <section class="bg-gradient-to-br from-amber-50 via-orange-50 to-yellow-50 border-y border-amber-200">
        <div class="max-w-4xl mx-auto py-16 px-6 text-center">
            <h2 class="text-3xl md:text-4xl font-bold text-slate-900 mb-4">
                ${i18n.homeDonateTitle}
            </h2>
            <p class="text-slate-600 text-lg md:text-xl max-w-2xl mx-auto mb-8 leading-relaxed">
                ${i18n.homeDonateDesc}
            </p>
            <div class="bg-white rounded-2xl shadow-lg p-8 max-w-md mx-auto border border-amber-100">
                <div class="text-4xl mb-4">🌱</div>
                <p class="text-slate-700 font-medium mb-6">
                    ${i18n.homeDonateEvery}
                </p>
                <a href="https://www.paypal.com/donate/?hosted_button_id=GNEYHUVDSPRWU"
                   target="_blank" rel="noopener noreferrer"
                   class="inline-flex w-full items-center justify-center rounded-xl bg-amber-500 hover:bg-amber-600 text-white px-8 py-4 font-semibold text-lg shadow-lg transition-all hover:scale-[1.02] hover:shadow-xl">
                    ${i18n.homeDonateBtn}
                </a>
            </div>
        </div>
    </section>

    <!-- Proposals Section -->
    <section class="bg-white">
        <div class="max-w-6xl mx-auto py-16 md:py-24 px-6">
            <div class="grid md:grid-cols-2 gap-12 lg:gap-20 items-start">
                <div class="space-y-6 self-center">
                    <span class="inline-block px-3 py-1 bg-slate-100 text-slate-700 text-sm font-medium rounded-full">
                        ${i18n.homeProposalsTag}
                    </span>
                    <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                        ${i18n.homeProposalsTitle}
                    </h2>
                    <p class="text-slate-600 text-lg leading-relaxed">
                        ${i18n.homeProposalsDesc}
                    </p>
                </div>
                <div class="space-y-8">
                    <#if upcomingHighlights?has_content>
                        <div>
                            <h3 class="text-lg font-semibold text-slate-900 mb-4 flex items-center gap-2">
                                <span class="w-2 h-2 bg-emerald-500 rounded-full"></span>
                                ${i18n.homeUpcomingLabel}
                            </h3>
                            <div class="space-y-3">
                                <#list upcomingHighlights as item>
                                    <div
                                        class="bg-slate-50 rounded-xl p-4 border border-slate-200 hover:border-slate-300 hover:bg-slate-100 transition-colors cursor-pointer"
                                        onclick="location.href='${votePathPrefix}${item.id}'"
                                        >
                                        <div class="font-medium text-slate-900">${item.title}</div>
                                        <div class="text-sm text-slate-500 mt-1">${item.date}</div>
                                    </div>
                                </#list>
                            </div>
                            <a href="${upcomingPath}"
                               class="inline-flex mt-4 h-10 items-center justify-center rounded-lg bg-slate-900 px-6 text-sm font-medium text-white hover:bg-slate-800 transition-all">
                                ${i18n.homeSeeAllUpcoming}
                            </a>
                        </div>
                    </#if>

                    <#if finishedHighlights?has_content>
                        <div>
                            <h3 class="text-lg font-semibold text-slate-900 mb-4 flex items-center gap-2">
                                <span class="w-2 h-2 bg-slate-400 rounded-full"></span>
                                ${i18n.homeFinishedLabel}
                            </h3>
                            <div class="space-y-3">
                                <#list finishedHighlights as item>
                                    <div
                                        class="bg-slate-50 rounded-xl p-4 border border-slate-200 hover:border-slate-300 hover:bg-slate-100 transition-colors cursor-pointer"
                                        onclick="location.href='${resultPathPrefix}${item.id}'"
                                        >
                                        <div class="font-medium text-slate-900">${item.title}</div>
                                        <div class="text-sm text-slate-500 mt-1">${item.date}</div>
                                    </div>
                                </#list>
                            </div>
                            <a href="${finishedPath}"
                               class="inline-flex mt-4 h-10 items-center justify-center rounded-lg border-2 border-slate-300 bg-white px-6 text-sm font-medium text-slate-700 hover:bg-slate-50 transition-all">
                                ${i18n.homeSeeAllFinished}
                            </a>
                        </div>
                    </#if>
                </div>
            </div>
        </div>
    </section>

    <!-- Voting on the website -->
    <section class="bg-slate-50 border-y border-slate-200">
        <div class="max-w-4xl mx-auto py-16 md:py-24 px-6">
            <div class="text-center mb-12">
                <span class="inline-block px-3 py-1 bg-slate-200 text-slate-700 text-sm font-medium rounded-full mb-4">
                    ${i18n.homeVotingTag}
                </span>
                <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                    ${i18n.homeVotingTitle}
                </h2>
            </div>
            <div class="space-y-6 text-slate-600 text-lg leading-relaxed">
                <p>${i18n.homeVotingDesc}</p>
                <div class="bg-white rounded-xl p-6 border border-slate-200">
                    <h3 class="font-semibold text-slate-900 mb-3">${i18n.homeVotingHowTo}</h3>
                    <ol class="space-y-2 text-base">
                      <li class="flex items-start gap-3">
                          <span class="flex-shrink-0 w-6 h-6 bg-slate-900 text-white rounded-full flex items-center justify-center text-sm font-bold">1</span>
                          <span>${i18n.homeVotingStep1}</span>
                      </li>
                      <li class="flex items-start gap-3">
                          <span class="flex-shrink-0 w-6 h-6 bg-slate-400 text-white rounded-full flex items-center justify-center text-sm font-bold">2</span>
                          <span>
                              <span class="inline-flex items-center gap-2">
                                  <span class="text-xs font-semibold text-slate-500 bg-slate-100 px-2 py-0.5 rounded">${i18n.homeVotingStep2tag}</span>
                              </span>
                              <span class="block mt-1">${i18n.homeVotingStep2}</span>
                          </span>
                      </li>
                      <li class="flex items-start gap-3">
                          <span class="flex-shrink-0 w-6 h-6 bg-slate-900 text-white rounded-full flex items-center justify-center text-sm font-bold">3</span>
                          <span>${i18n.homeVotingStep3prefix}<a href="${upcomingPath}" class="text-slate-900 underline hover:no-underline">${i18n.upcomingLabel}</a>${i18n.homeVotingStep3suffix}</span>
                      </li>
                    </ol>
                </div>
                <p>${i18n.homeVotingNote}</p>
                <p class="text-slate-500">${i18n.homeVotingAnon}</p>
            </div>
        </div>
    </section>

    <!-- About proposals -->
    <section class="bg-white">
        <div class="max-w-4xl mx-auto py-16 md:py-24 px-6">
            <div class="text-center mb-12">
                <span class="inline-block px-3 py-1 bg-slate-100 text-slate-700 text-sm font-medium rounded-full mb-4">
                    ${i18n.homeAboutTag}
                </span>
                <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                    ${i18n.homeAboutTitle}
                </h2>
            </div>
            <div class="space-y-6 text-slate-600 text-lg leading-relaxed">
                <p>${i18n.homeAboutDesc1}</p>
                <p>${i18n.homeAboutDesc2}</p>
            </div>
        </div>
    </section>

    <!-- Examples Section -->
    <section class="bg-slate-50 border-y border-slate-200">
        <div class="max-w-6xl mx-auto py-16 md:py-24 px-6">
            <div class="text-center mb-16">
                <span class="inline-block px-3 py-1 bg-slate-200 text-slate-700 text-sm font-medium rounded-full mb-4">
                    ${i18n.homeExampleTag}
                </span>
                <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                    ${i18n.homeExampleTitle}
                </h2>
            </div>
            <div class="space-y-16">
                <!-- Example 1 -->
                <div class="grid lg:grid-cols-2 gap-10 items-center">
                    <div>
                        <div class="inline-block px-3 py-1 bg-red-100 text-red-700 text-sm font-medium rounded-full mb-4">
                            ${i18n.homeEx1Tag}
                        </div>
                        <h3 class="text-2xl font-bold text-slate-900 mb-4">${i18n.homeEx1Title}</h3>
                        <p class="text-slate-600 text-lg mb-4 leading-relaxed">${i18n.homeEx1Desc1}</p>
                        <p class="text-slate-600 text-lg mb-6 leading-relaxed">${i18n.homeEx1Desc2}</p>
                        <div class="bg-slate-100 p-4 rounded-xl text-sm text-slate-700 hidden md:block">${i18n.homeEx1Note}</div>
                    </div>
                    <div>
                        <img src="/dd-example1.png" alt="${i18n.homeEx1Alt}" class="rounded-2xl shadow-xl md:scale-[1.1] border border-slate-200 mb-3 lg:mb-0">
                        <div class="bg-slate-100 p-4 rounded-xl text-sm text-slate-700 md:hidden">${i18n.homeEx1Note}</div>
                    </div>
                </div>
                <!-- Example 2 -->
                <div class="grid lg:grid-cols-2 gap-10 items-center">
                    <div>
                        <div class="inline-block px-3 py-1 bg-emerald-100 text-emerald-700 text-sm font-medium rounded-full mb-4">
                            ${i18n.homeEx2Tag}
                        </div>
                        <h3 class="text-2xl font-bold text-slate-900 mb-4">${i18n.homeEx2Title}</h3>
                        <p class="text-slate-600 text-lg mb-4 leading-relaxed">${i18n.homeEx2Desc1}</p>
                        <p class="text-slate-600 text-lg mb-6 leading-relaxed">${i18n.homeEx2Desc2}</p>
                        <div class="bg-slate-100 p-4 rounded-xl text-sm text-slate-700 hidden md:block">${i18n.homeEx2Note}</div>
                    </div>
                    <div>
                        <img src="/dd-example2.png" alt="${i18n.homeEx2Alt}" class="rounded-2xl shadow-xl md:scale-[1.1] border border-slate-200 mb-3 lg:mb-0">
                        <div class="bg-slate-100 p-4 rounded-xl text-sm text-slate-700 md:hidden">${i18n.homeEx2Note}</div>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <!-- FAQ Section -->
    <section id="faq" class="bg-white">
        <div class="max-w-3xl mx-auto py-16 px-6">
            <div class="text-center mb-12">
                <span class="inline-block px-3 py-1 bg-slate-100 text-slate-700 text-sm font-medium rounded-full mb-4">
                    ${i18n.homeFaqTag}
                </span>
                <h2 class="text-3xl md:text-4xl font-bold text-slate-900">
                    ${i18n.homeFaqTitle}
                </h2>
            </div>
            <div class="space-y-3">
                <#list [
                    {"q": i18n.homeFaqQ1, "a": i18n.homeFaqA1},
                    {"q": i18n.homeFaqQ2, "a": i18n.homeFaqA2},
                    {"q": i18n.homeFaqQ3, "a": i18n.homeFaqA3},
                    {"q": i18n.homeFaqQ4, "a": i18n.homeFaqA4},
                    {"q": i18n.homeFaqQ5, "a": i18n.homeFaqA5},
                    {"q": i18n.homeFaqQ6, "a": i18n.homeFaqA6}
                    {"q": i18n.homeFaqQ7, "a": i18n.homeFaqA7}

                ] as faq>
                <details class="group bg-slate-50 rounded-xl border border-slate-200 overflow-hidden">
                    <summary class="flex items-center justify-between cursor-pointer px-6 py-5 hover:bg-slate-100 transition-colors">
                        <span class="font-medium text-slate-900">${faq.q}</span>
                        <svg class="w-5 h-5 text-slate-500 transition-transform duration-200 group-open:rotate-180" viewBox="0 0 20 20" fill="currentColor">
                            <path fill-rule="evenodd" d="M5.23 7.21a.75.75 0 011.06.02L10 10.94l3.71-3.71a.75.75 0 011.08 1.04l-4.25 4.25a.75.75 0 01-1.08 0L5.21 8.27a.75.75 0 01.02-1.06z" clip-rule="evenodd"/>
                        </svg>
                    </summary>
                    <div class="px-6 pb-5 text-slate-600 leading-relaxed">${faq.a}</div>
                </details>
                </#list>
            </div>
        </div>
    </section>

    <!-- Final CTA -->
    <section class="bg-slate-900 text-white">
        <div class="max-w-4xl mx-auto py-16 md:py-20 px-6 text-center">
            <h2 class="text-3xl md:text-4xl font-bold mb-4">
                ${i18n.homeCtaTitle}
            </h2>
            <p class="text-slate-300 text-lg md:text-xl max-w-2xl mx-auto mb-8">
                ${i18n.homeCtaDesc}
            </p>
            <div class="flex flex-col sm:flex-row gap-4 justify-center">
              <#if !loggedIn?if_exists>
                <a href="/login"
                   class="inline-flex h-12 items-center justify-center rounded-lg bg-white text-slate-900 px-8 text-base font-semibold hover:bg-slate-100 transition-all">
                    ${i18n.homeCtaCreateAccount}
                </a>
              </#if>
                <a href="https://www.paypal.com/donate/?hosted_button_id=GNEYHUVDSPRWU"
                   target="_blank" rel="noopener noreferrer"
                   class="inline-flex h-12 items-center justify-center rounded-lg bg-amber-500 text-white px-8 text-base font-semibold hover:bg-amber-600 transition-all">
                    ${i18n.homeCtaDonate}
                </a>
            </div>
        </div>
    </section>
</#macro>
