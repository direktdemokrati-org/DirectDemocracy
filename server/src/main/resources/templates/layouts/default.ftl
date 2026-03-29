<#include "/layouts/base.ftl" />
<#macro layout>
	<main class="flex-grow mx-auto pt-8 pb-16 w-full px-4 max-w-screen-xl">
		<#if mainContent?exists>
			<@mainContent/>
		</#if>
	</main>
</#macro>