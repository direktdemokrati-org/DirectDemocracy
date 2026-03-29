<#include "/layouts/base.ftl" />
<#macro layout>
	<#if mainContent?exists>
		<@mainContent/>
	</#if>
</#macro>