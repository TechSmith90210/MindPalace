-- Run only after rolling back the restriction, and only if no released app uses the view.
drop view public.public_profiles;
notify pgrst, 'reload schema';
