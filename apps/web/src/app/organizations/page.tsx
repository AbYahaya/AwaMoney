// Organizations workspace for creating orgs, accepting invites, and managing members.
"use client";

import Link from "next/link";
import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useAuth } from "@/components/auth/auth-provider";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { StatusBadge } from "@/components/ui/status-badge";
import { apiClient } from "@/lib/api/client";
import { extractApiErrorMessage } from "@/lib/api/error";
import type { components } from "@/lib/api/schema";

type Organization = components["schemas"]["OrganizationResponse"];
type Member = components["schemas"]["MemberResponse"];
type Invitation = components["schemas"]["InvitationResponse"];
type OrganizationRole = Organization["currentUserRole"];
type MembershipStatus = Member["status"];

const ROLES: OrganizationRole[] = ["OWNER", "ADMIN", "TREASURER", "SIGNATORY", "MEMBER"];
const STATUSES: MembershipStatus[] = ["ACTIVE", "SUSPENDED", "REMOVED"];

export default function OrganizationsPage() {
  const { user, loading: authLoading } = useAuth();

  const [organizations, setOrganizations] = useState<Organization[]>([]);
  const [selectedOrgId, setSelectedOrgId] = useState<string | null>(null);
  const [members, setMembers] = useState<Member[]>([]);
  const [invitations, setInvitations] = useState<Invitation[]>([]);

  const [orgName, setOrgName] = useState("");
  const [orgDesc, setOrgDesc] = useState("");
  const [orgCurrency, setOrgCurrency] = useState("NGN");

  const [acceptToken, setAcceptToken] = useState("");
  const [inviteEmail, setInviteEmail] = useState("");
  const [inviteRole, setInviteRole] = useState<OrganizationRole>("MEMBER");
  const [latestLocalInviteToken, setLatestLocalInviteToken] = useState<string | null>(null);

  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const selectedOrg = organizations.find((o) => o.organizationId === selectedOrgId) ?? null;
  const isSelectedAdmin =
    selectedOrg?.currentUserRole === "OWNER" || selectedOrg?.currentUserRole === "ADMIN";

  const loadOrganizations = useCallback(async () => {
    const { data, response } = await apiClient.GET("/api/v1/organizations");
    if (response.ok && data) {
      setOrganizations(data);
      setSelectedOrgId((prev) =>
        prev && data.some((o) => o.organizationId === prev)
          ? prev
          : (data[0]?.organizationId ?? null)
      );
    }
  }, []);

  const loadOrganizationDetails = useCallback(
    async (orgId: string, canManageInvites: boolean) => {
      const membersRes = await apiClient.GET("/api/v1/organizations/{organizationId}/members", {
        params: { path: { organizationId: orgId } },
      });
      if (membersRes.response.ok && membersRes.data) {
        setMembers(membersRes.data);
      }

      if (canManageInvites) {
        const invitesRes = await apiClient.GET("/api/v1/organizations/{organizationId}/invites", {
          params: { path: { organizationId: orgId } },
        });
        if (invitesRes.response.ok && invitesRes.data) {
          setInvitations(invitesRes.data);
        }
      } else {
        setInvitations([]);
      }
    },
    []
  );

  useEffect(() => {
    if (authLoading || !user) {
      return;
    }
    let cancelled = false;
    void (async () => {
      const { data, response } = await apiClient.GET("/api/v1/organizations");
      if (!cancelled && response.ok && data) {
        setOrganizations(data);
        setSelectedOrgId((prev) =>
          prev && data.some((o) => o.organizationId === prev)
            ? prev
            : (data[0]?.organizationId ?? null)
        );
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [authLoading, user]);

  useEffect(() => {
    if (!selectedOrg) {
      return;
    }
    let cancelled = false;
    void (async () => {
      const membersRes = await apiClient.GET("/api/v1/organizations/{organizationId}/members", {
        params: { path: { organizationId: selectedOrg.organizationId } },
      });
      if (!cancelled && membersRes.response.ok && membersRes.data) {
        setMembers(membersRes.data);
      }

      if (isSelectedAdmin) {
        const invitesRes = await apiClient.GET("/api/v1/organizations/{organizationId}/invites", {
          params: { path: { organizationId: selectedOrg.organizationId } },
        });
        if (!cancelled && invitesRes.response.ok && invitesRes.data) {
          setInvitations(invitesRes.data);
        }
      } else if (!cancelled) {
        setInvitations([]);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [selectedOrg, isSelectedAdmin]);

  const visibleMembers = selectedOrg ? members : [];
  const visibleInvitations = selectedOrg && isSelectedAdmin ? invitations : [];

  async function handleCreateOrg(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setFeedback(null);

    const { data, error: apiError, response } = await apiClient.POST("/api/v1/organizations", {
      body: {
        name: orgName,
        description: orgDesc.trim() ? orgDesc : undefined,
        defaultCurrency: orgCurrency,
      },
    });
    if (!response.ok || !data) {
      setError(extractApiErrorMessage(apiError, "Failed to create organization."));
      return;
    }

    setOrgName("");
    setOrgDesc("");
    setFeedback(`Created "${data.name}" (${data.slug}).`);
    await loadOrganizations();
    setSelectedOrgId(data.organizationId);
  }

  async function handleAcceptInvite(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setFeedback(null);

    const { data, error: apiError, response } = await apiClient.POST("/api/v1/invitations/accept", {
      body: { token: acceptToken },
    });
    if (!response.ok || !data) {
      setError(extractApiErrorMessage(apiError, "Failed to accept invitation."));
      return;
    }

    setAcceptToken("");
    setFeedback(`Joined organization with role ${data.role}.`);
    await loadOrganizations();
    setSelectedOrgId(data.organizationId);
  }

  async function handleInviteMember(event: FormEvent) {
    event.preventDefault();
    if (!selectedOrg) return;
    setError(null);
    setFeedback(null);
    setLatestLocalInviteToken(null);

    const { data, error: apiError, response } = await apiClient.POST(
      "/api/v1/organizations/{organizationId}/invites",
      {
        params: { path: { organizationId: selectedOrg.organizationId } },
        body: { email: inviteEmail, role: inviteRole },
      }
    );
    if (!response.ok || !data) {
      setError(extractApiErrorMessage(apiError, "Failed to send invitation."));
      return;
    }

    setInviteEmail("");
    setFeedback(`Invitation issued for ${data.email} as ${data.role}.`);
    if (data.localInviteToken) {
      setLatestLocalInviteToken(data.localInviteToken);
    }
    await loadOrganizationDetails(selectedOrg.organizationId, true);
  }

  async function handleRevokeInvite(invitationId: string) {
    if (!selectedOrg) return;
    setError(null);
    setFeedback(null);

    const { error: apiError, response } = await apiClient.POST(
      "/api/v1/organizations/{organizationId}/invites/{invitationId}/revoke",
      {
        params: {
          path: { organizationId: selectedOrg.organizationId, invitationId },
        },
      }
    );
    if (!response.ok) {
      setError(extractApiErrorMessage(apiError, "Could not revoke invitation."));
      return;
    }
    setFeedback("Invitation revoked.");
    await loadOrganizationDetails(selectedOrg.organizationId, true);
  }

  async function handleUpdateMembership(
    membershipId: string,
    role: OrganizationRole,
    status: MembershipStatus
  ) {
    if (!selectedOrg) return;
    setError(null);
    setFeedback(null);

    const { error: apiError, response } = await apiClient.PATCH(
      "/api/v1/memberships/{membershipId}",
      {
        params: { path: { membershipId } },
        body: { role, status },
      }
    );
    if (!response.ok) {
      setError(extractApiErrorMessage(apiError, "Could not update membership."));
      return;
    }
    setFeedback("Membership updated.");
    await loadOrganizations();
    await loadOrganizationDetails(selectedOrg.organizationId, isSelectedAdmin);
  }

  if (authLoading) {
    return <p className="text-sm text-slate-500">Checking session…</p>;
  }

  if (!user) {
    return (
      <Card>
        <CardHeader>
          <CardTitle>Organizations &amp; Memberships</CardTitle>
          <CardDescription>
            Sign in or register an account to create organizations and manage members.
          </CardDescription>
        </CardHeader>
        <CardContent className="flex gap-3">
          <Link
            href="/login"
            className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800"
          >
            Sign in
          </Link>
          <Link
            href="/register"
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-800 hover:bg-slate-50"
          >
            Create account
          </Link>
        </CardContent>
      </Card>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">
          Organizations &amp; Memberships
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Signed in as <span className="font-medium">{user.fullName}</span> ({user.email})
        </p>
      </div>

      {feedback && (
        <div className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-2.5 text-sm text-emerald-800">
          {feedback}
        </div>
      )}
      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-sm text-rose-700">
          {error}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Create Organization</CardTitle>
            <CardDescription>
              Assigns you as initial OWNER in an atomic transaction.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={(e) => void handleCreateOrg(e)} className="space-y-3">
              <input
                type="text"
                required
                minLength={2}
                value={orgName}
                onChange={(e) => setOrgName(e.target.value)}
                placeholder="Organization name (e.g. Awa Alumni)"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
              />
              <div className="flex gap-2">
                <input
                  type="text"
                  value={orgDesc}
                  onChange={(e) => setOrgDesc(e.target.value)}
                  placeholder="Optional description"
                  className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
                />
                <input
                  type="text"
                  required
                  maxLength={3}
                  minLength={3}
                  value={orgCurrency}
                  onChange={(e) => setOrgCurrency(e.target.value.toUpperCase())}
                  className="w-20 rounded-lg border border-slate-300 px-3 py-2 text-center font-mono text-sm uppercase focus:border-slate-900 focus:outline-none"
                />
              </div>
              <button
                type="submit"
                className="rounded-lg bg-slate-900 px-4 py-2 text-xs font-medium text-white hover:bg-slate-800"
              >
                Create Organization
              </button>
            </form>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Accept Invitation</CardTitle>
            <CardDescription>
              Redeem an invite token issued to your registered email address.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={(e) => void handleAcceptInvite(e)} className="space-y-3">
              <input
                type="text"
                required
                value={acceptToken}
                onChange={(e) => setAcceptToken(e.target.value)}
                placeholder="Paste invitation token"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-xs focus:border-slate-900 focus:outline-none"
              />
              <button
                type="submit"
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-xs font-medium text-slate-800 hover:bg-slate-50"
              >
                Join Organization
              </button>
            </form>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Your Organizations ({organizations.length})</CardTitle>
          <CardDescription>
            Select an organization to inspect members and invitations.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {organizations.length === 0 ? (
            <p className="text-sm text-slate-500">
              No active memberships yet. Create an organization or accept an invitation above.
            </p>
          ) : (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {organizations.map((org) => {
                const active = org.organizationId === selectedOrgId;
                return (
                  <button
                    key={org.organizationId}
                    type="button"
                    onClick={() => setSelectedOrgId(org.organizationId)}
                    className={`rounded-xl border p-4 text-left transition-colors ${
                      active
                        ? "border-slate-900 bg-slate-50"
                        : "border-slate-200 bg-white hover:border-slate-300"
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-slate-900">{org.name}</span>
                      <StatusBadge label={org.currentUserRole} variant="neutral" />
                    </div>
                    <div className="mt-1 font-mono text-xs text-slate-500">
                      {org.slug} • {org.defaultCurrency}
                    </div>
                  </button>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      {selectedOrg && (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Members — {selectedOrg.name}</CardTitle>
              <CardDescription>
                Role changes and removals are enforced server-side with last-owner protection.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-3">
              {visibleMembers.map((member) => (
                <div
                  key={member.membershipId}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-slate-100 bg-slate-50 p-3"
                >
                  <div>
                    <div className="text-sm font-medium text-slate-900">
                      {member.fullName}
                    </div>
                    <div className="text-xs text-slate-500">{member.email}</div>
                  </div>
                  {isSelectedAdmin ? (
                    <div className="flex items-center gap-2">
                      <select
                        aria-label={`Role for ${member.email}`}
                        value={member.role}
                        onChange={(e) =>
                          void handleUpdateMembership(
                            member.membershipId,
                            e.target.value as OrganizationRole,
                            member.status
                          )
                        }
                        className="rounded border border-slate-300 bg-white px-2 py-1 text-xs"
                      >
                        {ROLES.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </select>
                      <select
                        aria-label={`Status for ${member.email}`}
                        value={member.status}
                        onChange={(e) =>
                          void handleUpdateMembership(
                            member.membershipId,
                            member.role,
                            e.target.value as MembershipStatus
                          )
                        }
                        className="rounded border border-slate-300 bg-white px-2 py-1 text-xs"
                      >
                        {STATUSES.map((s) => (
                          <option key={s} value={s}>
                            {s}
                          </option>
                        ))}
                      </select>
                    </div>
                  ) : (
                    <StatusBadge label={`${member.role} (${member.status})`} variant="neutral" />
                  )}
                </div>
              ))}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Invitations — {selectedOrg.name}</CardTitle>
              <CardDescription>
                {isSelectedAdmin
                  ? "Invite members by email and assign their initial role."
                  : "Only OWNER or ADMIN members can invite or revoke invitations."}
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              {isSelectedAdmin && (
                <form onSubmit={(e) => void handleInviteMember(e)} className="flex flex-wrap gap-2">
                  <input
                    type="email"
                    required
                    value={inviteEmail}
                    onChange={(e) => setInviteEmail(e.target.value)}
                    placeholder="invitee@example.com"
                    className="min-w-[180px] flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
                  />
                  <select
                    value={inviteRole}
                    onChange={(e) => setInviteRole(e.target.value as OrganizationRole)}
                    className="rounded-lg border border-slate-300 bg-white px-2.5 py-2 text-xs font-medium"
                  >
                    {ROLES.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                  <button
                    type="submit"
                    className="rounded-lg bg-slate-900 px-3.5 py-2 text-xs font-medium text-white hover:bg-slate-800"
                  >
                    Send Invite
                  </button>
                </form>
              )}

              {latestLocalInviteToken && (
                <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900">
                  <p className="font-semibold">Local Dev Invite Token (copy to test acceptance):</p>
                  <p className="mt-1 break-all font-mono">{latestLocalInviteToken}</p>
                </div>
              )}

              {visibleInvitations.length > 0 && (
                <ul className="divide-y divide-slate-100">
                  {visibleInvitations.map((inv) => (
                    <li
                      key={inv.invitationId}
                      className="flex items-center justify-between gap-2 py-2 text-xs"
                    >
                      <div>
                        <span className="font-medium text-slate-800">{inv.email}</span>
                        <span className="ml-2 text-slate-500">
                          {inv.role} • {inv.status}
                        </span>
                      </div>
                      {inv.status === "PENDING" && (
                        <button
                          type="button"
                          onClick={() => void handleRevokeInvite(inv.invitationId)}
                          className="rounded border border-slate-300 px-2 py-1 text-[11px] font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Revoke
                        </button>
                      )}
                    </li>
                  ))}
                </ul>
              )}
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}
