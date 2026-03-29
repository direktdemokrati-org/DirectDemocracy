<#include "/layouts/default.ftl" />
<#macro mainContent>
    <div class="flex flex-col min-h-[calc(100vh-32rem)]">
        <!-- Profile and login sections -->
        <div class="bg-white shadow rounded-lg p-6 mb-8">
            <h2 class="text-2xl font-semibold mb-4">${i18n.profileTitle}</h2>
            <p class="mb-8">
                ${i18n.loggedInAs} ${profile.getAttribute("email")!""}
            </p>
           <p class="mb-8">
                <#if verified>
                    <b> ${i18n.isVerified} </b>
                <#else>
                    <b> ${i18n.notVerified} </b>
                </#if>
            </p>


        </div>
    </div>
    <div class="bg-white shadow rounded-lg flex flex-row p-6 gap-4 justify-center">
        <#if loggedIn?if_exists>
            <a href="/updatepassword" class="btn btn-primary">${i18n.changePassword}</a>
            <a href="/updateprofile" class="btn btn-primary">${i18n.changeProfile}</a>
            <a href="/logout" class="btn btn-danger">${i18n.logout}</a>
        </#if>
    </div>
    <!-- Delete section at the bottom -->
    <div class="pt-8">
        <div class="flex flex-col gap-4">
            <button class="bg-red-600 text-white py-2 px-4 rounded hover:bg-red-700" onclick="deleteAccount()">${i18n.deleteProfile}</button>
        </div>
    </div>
</#macro>
<#macro scripts>
    <script src="/js/profile.js"></script>
</#macro>