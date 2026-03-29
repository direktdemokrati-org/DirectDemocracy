<#include "/layouts/default.ftl" />
<#macro mainContent>
	<section class="bg-white shadow rounded-lg p-6 mb-8">
        <h1 class="text-2xl font-semibold mb-2">How we handle your personal data</h1>
        <p class="mb-4">
            We collect certain personal data in order to deliver functionality to our users.
        </p>
        <h2 class="text-xl font-semibold mb-4">What data is collected and how?</h2>
        <p class="mb-4">
            Only personal data for registered users is stored, which includes:
        </p>
        <ul class="list-disc list-inside mb-4">
            <li>
                Email address (required for registration)
            </li>
            <li>
                Mobile phone number in hashed format (required for account verification)
            </li>
            <li>
                Optional profile data: birth year, gender, and region
            </li>
        </ul>
        <p class="mb-4">
            This data is provided by the user.
        </p>
        <p class="mb-4">
            When voting on proposals, your vote is not associated with your account — only that you have voted.
        </p>

        <h2 class="text-xl font-semibold mb-4">For what purposes is data collected?</h2>
		<p class="mb-4">
			We collect personal data for the following purposes:
            <ul class="list-disc list-inside mb-4">
                <li>To verify users so that the same individual cannot vote more than once</li>
                <li>To generate anonymous statistics</li>
            </ul>
        </p>

        <h2 class="text-xl font-semibold mb-4">How long do we store your data?</h2>
        <p class="mb-4">
            The optional profile data is stored for as long as the user has given their consent — that is, for as long as the user has an account and has the optional data entered in their <a href="/profil">profile</a>. The user can remove the optional data from their profile at any time, after which it is permanently deleted from our systems. If the user chooses to delete their account, all associated data is also deleted, including votes on proposals (but not what the user voted on, as that is anonymous). If a user is inactive for an extended period, the account may be deleted by us, and all associated data will be deleted in that case as well.<br>
        </p>
        <p class="mb-4">
            Personal data that has been aggregated into statistics is not deleted, as it has lost its association with any individual user.
        </p>
        <h2 class="text-xl font-semibold mb-4">Who do we share your data with?</h2>
        <p class="mb-4">
            We do not share personal data with any third parties.
        </p>
        <h2 class="text-xl font-semibold mb-4">How do I request my data?</h2>
        <p class="mb-4">
            The information stored is the same as what you can see on your own <a href="/profil">profile</a>. In accordance with the General Data Protection Regulation (GDPR), you may also request the information associated with your user account — in that case, please contact <a href="mailto:info@direktdemokrati.org">info@direktdemokrati.org</a> using the same email address you registered your account with.
        </p>
        <p class="text-gray-700 mb-4"></p>
	</section>
</#macro>
