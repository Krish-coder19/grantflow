/*
 * ======================================================================
 * FILE: nav.js
 * Sidebar menu entries for each role. Every role gets Dashboard first and
 * Notifications + My Profile last; byRole adds the role-specific links in between.
 * To add a menu link for a role, add { to: '/path', label: 'Text' } to that role.
 * ======================================================================
 */
// Sidebar entries per role (A7 §3.1 navigation).
// First entry for everyone.
const head = [{ to: '/', label: 'Dashboard', end: true }];
// Last entries for everyone.
const tail = [
  { to: '/notifications', label: 'Notifications' },
  { to: '/profile', label: 'My Profile' },
];

// Role-specific menu entries.
const byRole = {
  APPLICANT: [
    { to: '/calls', label: 'Grant Calls' },
    { to: '/applications', label: 'My Applications' },
  ],
  MENTOR: [{ to: '/applications', label: 'Mentored Proposals' }],
  REVIEWER: [
    { to: '/assignments', label: 'Review Assignments' },
    { to: '/applications', label: 'Assigned Applications' },
  ],
  ADMIN: [
    { to: '/applications', label: 'Applications' },
    { to: '/admin/calls', label: 'Grant Calls' },
    { to: '/reports', label: 'Reports' },
    { to: '/admin/users', label: 'Manage Users' },
    { to: '/admin/audit', label: 'Audit Log' },
  ],
  FINANCE: [
    { to: '/finance/allocate', label: 'Allocate Funds' },
    { to: '/finance/allocations', label: 'Allocations' },
    { to: '/finance/pools', label: 'Fund Pools' },
    { to: '/reports/funds', label: 'Fund Report' },
  ],
  MANAGEMENT: [
    { to: '/applications', label: 'Applications' },
    { to: '/reports', label: 'Reports' },
  ],
};

// Returns the full menu for a role.
export function navFor(role) {
  return [...head, ...(byRole[role] || []), ...tail];
}
