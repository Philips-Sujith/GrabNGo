import { useEffect, useState } from 'react';
import {
  AlertCircle,
  BadgeCheck,
  Calendar,
  CheckCircle2,
  Edit3,
  Loader2,
  Lock,
  Phone,
  Save,
  User,
  X,
} from 'lucide-react';
import { studentApi } from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function ProfilePage() {
  const { updateStoredUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({
    fullName: '',
    mobileNumber: '',
    currentPassword: '',
    newPassword: '',
    confirmNewPassword: '',
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    let active = true;
    studentApi
      .getProfile()
      .then((data) => {
        if (!active) return;
        setProfile(data);
        setForm({
          fullName: data.fullName || data.name || '',
          mobileNumber: data.mobileNumber || data.phone || '',
          currentPassword: '',
          newPassword: '',
          confirmNewPassword: '',
        });
      })
      .catch((err) => {
        if (active) setError(err.message || 'Could not load profile.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleCancel = () => {
    if (profile) {
      setForm({
        fullName: profile.fullName || profile.name || '',
        mobileNumber: profile.mobileNumber || profile.phone || '',
        currentPassword: '',
        newPassword: '',
        confirmNewPassword: '',
      });
    }
    setEditing(false);
    setError('');
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!form.fullName.trim()) {
      setError('Full name is required.');
      return;
    }
    if (!/^[0-9]{10}$/.test(form.mobileNumber.trim())) {
      setError('Enter a valid 10-digit mobile number.');
      return;
    }

    setSaving(true);
    try {
      const updated = await studentApi.updateProfile({
        fullName: form.fullName.trim(),
        mobileNumber: form.mobileNumber.trim(),
        currentPassword: form.currentPassword || null,
        newPassword: form.newPassword || null,
        confirmNewPassword: form.confirmNewPassword || null,
      });
      setProfile(updated);
      updateStoredUser(updated);
      setEditing(false);
      setSuccess('Profile updated successfully.');
      setForm((prev) => ({
        ...prev,
        currentPassword: '',
        newPassword: '',
        confirmNewPassword: '',
      }));
    } catch (err) {
      setError(err.message || 'Failed to update profile.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="flex min-h-[300px] items-center justify-center">
        <Loader2 className="h-7 w-7 animate-spin text-brand-600" />
      </div>
    );
  }

  return (
    <div className="max-w-3xl space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Student Profile</h1>
          <p className="mt-1 text-sm text-slate-600">
            Manage your contact information and account security.
          </p>
        </div>
        {!editing && (
          <button type="button" onClick={() => setEditing(true)} className="btn-secondary">
            <Edit3 className="h-4 w-4" />
            Edit Profile
          </button>
        )}
      </div>

      {success && (
        <div className="flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-800">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{success}</span>
        </div>
      )}

      {error && (
        <div className="flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {profile && !editing && (
        <div className="card p-6 space-y-5">
          <div className="grid gap-5 sm:grid-cols-2">
            <div className="flex items-start gap-3">
              <div className="rounded-xl bg-brand-50 p-2.5 text-brand-600">
                <BadgeCheck className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium uppercase tracking-wider text-slate-500">
                  Registration Number
                </p>
                <p className="mt-0.5 text-base font-semibold text-slate-900">
                  {profile.registrationNumber}
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3">
              <div className="rounded-xl bg-slate-100 p-2.5 text-slate-600">
                <User className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium uppercase tracking-wider text-slate-500">Full Name</p>
                <p className="mt-0.5 text-base font-semibold text-slate-900">{profile.fullName}</p>
              </div>
            </div>

            <div className="flex items-start gap-3">
              <div className="rounded-xl bg-slate-100 p-2.5 text-slate-600">
                <Phone className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium uppercase tracking-wider text-slate-500">
                  Mobile Number
                </p>
                <p className="mt-0.5 text-base font-semibold text-slate-900">
                  {profile.mobileNumber || 'Not provided'}
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3">
              <div className="rounded-xl bg-slate-100 p-2.5 text-slate-600">
                <Calendar className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium uppercase tracking-wider text-slate-500">
                  Account Created
                </p>
                <p className="mt-0.5 text-base font-semibold text-slate-900">
                  {profile.createdAt
                    ? new Date(profile.createdAt).toLocaleDateString('en-IN', {
                        day: 'numeric',
                        month: 'short',
                        year: 'numeric',
                      })
                    : '—'}
                </p>
              </div>
            </div>
          </div>
        </div>
      )}

      {profile && editing && (
        <form onSubmit={handleSave} className="card p-6 space-y-5">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700">
                Registration Number (Read-only)
              </label>
              <input type="text" value={profile.registrationNumber} disabled className="input-field" />
            </div>

            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="fullName">
                Full Name
              </label>
              <input
                id="fullName"
                type="text"
                value={form.fullName}
                onChange={(e) => setForm((p) => ({ ...p, fullName: e.target.value }))}
                className="input-field"
              />
            </div>

            <div className="sm:col-span-2">
              <label className="mb-1.5 block text-sm font-medium text-slate-700" htmlFor="mobileNumber">
                Mobile Number
              </label>
              <input
                id="mobileNumber"
                type="tel"
                value={form.mobileNumber}
                onChange={(e) => setForm((p) => ({ ...p, mobileNumber: e.target.value }))}
                className="input-field"
              />
            </div>
          </div>

          <div className="border-t border-slate-100 pt-5">
            <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-800">
              <Lock className="h-4 w-4 text-slate-500" />
              Change Password (Optional)
            </div>
            <div className="grid gap-4 sm:grid-cols-3">
              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-600" htmlFor="currentPassword">
                  Current Password
                </label>
                <input
                  id="currentPassword"
                  type="password"
                  value={form.currentPassword}
                  onChange={(e) => setForm((p) => ({ ...p, currentPassword: e.target.value }))}
                  placeholder="Required to change"
                  className="input-field"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-600" htmlFor="newPassword">
                  New Password
                </label>
                <input
                  id="newPassword"
                  type="password"
                  value={form.newPassword}
                  onChange={(e) => setForm((p) => ({ ...p, newPassword: e.target.value }))}
                  placeholder="Min 6 characters"
                  className="input-field"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-xs font-medium text-slate-600" htmlFor="confirmNewPassword">
                  Confirm New Password
                </label>
                <input
                  id="confirmNewPassword"
                  type="password"
                  value={form.confirmNewPassword}
                  onChange={(e) => setForm((p) => ({ ...p, confirmNewPassword: e.target.value }))}
                  placeholder="Re-enter new"
                  className="input-field"
                />
              </div>
            </div>
          </div>

          <div className="flex items-center justify-end gap-3 pt-2">
            <button type="button" onClick={handleCancel} className="btn-secondary">
              <X className="h-4 w-4" />
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
