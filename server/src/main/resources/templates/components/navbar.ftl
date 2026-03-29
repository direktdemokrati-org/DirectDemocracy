<nav style="background-color: #0A192F;">
	<div class="flex max-w-7xl w-full mx-auto justify-between p-4">
		<div class="flex flex-shrink-0 flex-nowrap items-center">
			<a class="flex gap-1 rounded-lg px-3 py-2 text-2xl leading-5 font-light text-white" href="/"><img src="/logo.svg" width="38" height="38">
				<div>DIREKT<br>DEMOKRATI</div>
			</a>
		</div>
		<div class="lg:flex flex-shrink-0 flex-nowrap items-center hidden">
			<a href="${upcomingPath}" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.upcomingLabel}</a>
			<a href="${finishedPath}" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.finishedLabel}</a>
			<#if parliament == "sweden">
				<a href="/dokument" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.documentLabel}</a>
			</#if>
			<#if loggedIn?if_exists>
				<a href="/profil" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.profileLabel}</a>
				<#else>
					<a href="/login" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.loginLabel}</a>
			</#if>
			<a href="/contact" class="rounded-lg px-3 py-2 font-semibold text-white hover:bg-gray-600">${i18n.contactLabel}</a>
		</div>
		<button id="menu-toggle" class="block lg:hidden p-4 focus:outline-none rounded-lg px-4 py-2 font-semibold text-white hover:bg-gray-600">
			<span class="block w-6 h-1 bg-white mb-1"></span>
			<span class="block w-6 h-1 bg-white mb-1"></span>
			<span class="block w-6 h-1 bg-white"></span>
		</button>
	</div>
	<div id="menu" class="hidden flex-col lg:space-x-6 p-4">
		<a href="${upcomingPath}" class="flex-grow rounded-lg px-3 py-2 my-2 font-semibold text-lg text-white hover:bg-gray-600">${i18n.upcomingLabel}</a>
		<a href="${finishedPath}" class="rounded-lg px-3 py-2 my-2 font-semibold text-lg text-white hover:bg-gray-600">${i18n.finishedLabel}</a>
		<#if parliament == "sweden">
			<a href="/dokument" class="rounded-lg px-3 py-2 my-2 font-semibold text-lg text-white hover:bg-gray-600">${i18n.documentLabel}</a>
		</#if>
		<#if loggedIn?if_exists>
			<a href="/profil" class="rounded-lg px-3 py-2 my-2  font-semibold text-lg text-white hover:bg-gray-600">${i18n.profileLabel}</a>
			<#else>
				<a href="/login" class="rounded-lg px-3 py-2 my-2 font-semibold text-lg text-white hover:bg-gray-600">${i18n.loginLabel}</a>
		</#if>
		<a href="/contact" class="rounded-lg px-3 py-2 my-2  font-semibold text-white text-lg hover:bg-gray-600">${i18n.contactLabel}</a>
	</div>
</nav>


<div id="error_message_box" class="bg-red-500 text-white rounded-md p-4 items-center gap-4 mt-4 mb-4 hidden">
	<svg data-id="31" xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none"
		stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="h-6 w-6">
		<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3"></path>
		<path d="M12 9v4"></path>
		<path d="M12 17h.01"></path>
	</svg>
</div>

<div id="success_message_box" class="bg-green-500 text-white rounded-md p-4 items-center gap-4 mt-4 mb-4 hidden">
	<svg data-id="31" xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none"
		stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="h-6 w-6">
		<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3"></path>
		<path d="M12 9v4"></path>
		<path d="M12 17h.01"></path>
	</svg>
</div>


<!-- Confirmation Box -->
<div id="confirmationBox"
	class="hidden items-center w-full max-w-md bg-white border border-gray-300 rounded-lg shadow-lg p-6 z-50">
	<p class="text-lg font-medium text-gray-700 mb-6">
		${i18n.confirmAction}
	</p>
	<div class="flex justify-end space-x-3">
		<button id="confirmProceed" class="bg-green-500 text-white py-2 px-4 rounded-lg shadow hover:bg-green-600">
			${i18n.confirmProceed}
		</button>
		<button id="confirmCancel" class="bg-red-500 text-white py-2 px-4 rounded-lg shadow hover:bg-red-600">
			${i18n.confirmCancel}
		</button>
	</div>
</div>
