<#include "/layouts/default.ftl" />
<#macro mainContent>
	<section class="bg-white shadow rounded-lg p-6 mb-8">
		<#if parliament == "sweden">
			<p class="text-gray-700 mb-4">
				Genom att använda direktdemokrati.org godkänner du följande villkor.
			</p>

			<h3 class="text-xl font-semibold mb-2">1. Personuppgifter</h3>
			<p class="text-gray-700 mb-4">
				Användaren godkänner hur vi <a href="/personuppgifter"> behandlar personuppgifter </a>.
			</p>
			<h3 class="text-xl font-semibold mb-2">2. Användaransvar</h3>
			<p class="text-gray-700 mb-4">
				Användaren ansvarar för att hålla sina kontouppgifter säkra.
			</p>

			<h3 class="text-xl font-semibold mb-2">3. Säkerhet och drift</h3>
			<p class="text-gray-700 mb-4">
				Vi gör vårt bästa för att hålla tjänsten säker och tillgänglig, men kan inte garantera oavbruten drift eller att tjänsten alltid fungerar utan fel.
			</p>
		<#else>
			<p class="text-gray-700 mb-4">
				By using direktdemokrati.org you agree to the following terms.
			</p>

			<h3 class="text-xl font-semibold mb-2">1. Personal Data</h3>
			<p class="text-gray-700 mb-4">
				You agree to how we <a href="/personuppgifter">handle personal data</a>.
			</p>

			<h3 class="text-xl font-semibold mb-2">2. User Responsibility</h3>
			<p class="text-gray-700 mb-4">
				You are responsible for keeping your account information secure.
			</p>

			<h3 class="text-xl font-semibold mb-2">3. Security and Operations</h3>
			<p class="text-gray-700 mb-4">
				We do our best to keep the service secure and available, but cannot guarantee uninterrupted operation or that the service will always function without errors.
			</p>
		</#if>
	</section>
</#macro>
